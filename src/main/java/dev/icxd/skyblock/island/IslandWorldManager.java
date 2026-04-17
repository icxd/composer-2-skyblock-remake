package dev.icxd.skyblock.island;

import dev.icxd.skyblock.profile.model.IslandState;
import dev.icxd.skyblock.profile.model.Profile;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class IslandWorldManager {
    public enum StorageMode {
        BUKKIT,
        SLIME
    }

    private final JavaPlugin plugin;
    private final StorageMode storageMode;
    private final String aspMongoCollection;
    private final long idleUnloadMillis;
    private final long unloadCheckIntervalTicks;
    private final Set<String> managedWorldNames;
    private final Map<String, Long> lastActivityByWorld;
    private final AspWorldBridge aspBridge;
    private BukkitTask unloadTask;

    public IslandWorldManager(
            JavaPlugin plugin,
            StorageMode storageMode,
            String mongoUri,
            String mongoDatabase,
            String aspMongoCollection,
            long idleUnloadSeconds,
            long unloadCheckIntervalSeconds) {
        this.plugin = plugin;
        this.storageMode = storageMode;
        this.aspMongoCollection = aspMongoCollection;
        this.idleUnloadMillis = Math.max(0L, idleUnloadSeconds) * 1000L;
        this.unloadCheckIntervalTicks = Math.max(1L, unloadCheckIntervalSeconds) * 20L;
        this.managedWorldNames = ConcurrentHashMap.newKeySet();
        this.lastActivityByWorld = new ConcurrentHashMap<>();
        this.aspBridge = storageMode == StorageMode.SLIME
                ? AspWorldBridge.create(plugin, mongoUri, mongoDatabase, aspMongoCollection)
                : AspWorldBridge.disabled();
    }

    public void start() {
        if (idleUnloadMillis <= 0L) {
            return;
        }
        this.unloadTask = Bukkit.getScheduler().runTaskTimer(
                plugin,
                this::unloadIdleWorlds,
                unloadCheckIntervalTicks,
                unloadCheckIntervalTicks);
    }

    public void shutdown() {
        if (unloadTask != null) {
            unloadTask.cancel();
        }
    }

    public void logStartupHealth() {
        plugin.getLogger().info("[IslandStorage] configuredMode=" + storageMode.name().toLowerCase() +
                ", unloadCheckSeconds=" + (unloadCheckIntervalTicks / 20L) +
                ", idleUnloadSeconds=" + (idleUnloadMillis / 1000L));

        if (storageMode == StorageMode.BUKKIT) {
            plugin.getLogger().info("[IslandStorage] activeMode=bukkit (filesystem worlds)");
            return;
        }

        plugin.getLogger().info("[IslandStorage] aspApiFound=" + aspBridge.apiFound() +
                ", aspMongoLoaderReady=" + aspBridge.loaderReady() +
                ", aspMongoCollection=" + aspMongoCollection);

        if (aspBridge.available()) {
            plugin.getLogger().info("[IslandStorage] activeMode=slime");
        } else {
            plugin.getLogger().warning("[IslandStorage] activeMode=bukkit fallbackReason=" + aspBridge.failureReason());
        }
    }

    public CompletableFuture<Boolean> teleportPlayerToIsland(Player player, Profile profile) {
        CompletableFuture<Boolean> future = new CompletableFuture<>();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                future.complete(false);
                return;
            }

            WorldLoadResult loadResult = ensureIslandWorldLoaded(profile.islandState());
            if (loadResult.world() == null) {
                future.complete(false);
                return;
            }

            IslandState island = profile.islandState();
            Location spawn = new Location(
                    loadResult.world(),
                    island.spawnX(),
                    island.spawnY(),
                    island.spawnZ(),
                    island.yaw(),
                    island.pitch());
            markWorldActive(loadResult.world().getName());

            player.teleportAsync(spawn).whenComplete((teleported, throwable) -> {
                if (throwable != null) {
                    future.completeExceptionally(throwable);
                    return;
                }
                future.complete(Boolean.TRUE.equals(teleported));
            });
        });
        return future;
    }

    private WorldLoadResult ensureIslandWorldLoaded(IslandState island) {
        String worldName = island.worldName();
        World world = Bukkit.getWorld(worldName);
        if (world != null) {
            managedWorldNames.add(worldName);
            markWorldActive(worldName);
            return new WorldLoadResult(world, false);
        }

        if (storageMode == StorageMode.SLIME && aspBridge.available()) {
            WorldLoadResult loadResult = aspBridge.loadOrCreateWorld(island);
            if (loadResult.world() != null) {
                managedWorldNames.add(worldName);
                markWorldActive(worldName);
                if (loadResult.newlyCreated()) {
                    bootstrapStarterIsland(loadResult.world(), island);
                }
                return loadResult;
            }
            plugin.getLogger().warning("Falling back to Bukkit world loading for " + worldName);
        }

        WorldCreator creator = new WorldCreator(worldName);
        creator.seed(island.seed());
        creator.generateStructures(false);
        creator.generator(new VoidChunkGenerator());
        world = creator.createWorld();
        if (world != null) {
            managedWorldNames.add(worldName);
            markWorldActive(worldName);
            bootstrapStarterIsland(world, island);
        }
        return new WorldLoadResult(world, true);
    }

    private void markWorldActive(String worldName) {
        lastActivityByWorld.put(worldName, System.currentTimeMillis());
    }

    private void unloadIdleWorlds() {
        long now = System.currentTimeMillis();
        for (String worldName : managedWorldNames.toArray(String[]::new)) {
            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                managedWorldNames.remove(worldName);
                lastActivityByWorld.remove(worldName);
                continue;
            }

            if (!world.getPlayers().isEmpty()) {
                markWorldActive(worldName);
                continue;
            }

            long lastActivity = lastActivityByWorld.getOrDefault(worldName, now);
            if (now - lastActivity < idleUnloadMillis) {
                continue;
            }

            boolean unloaded = Bukkit.unloadWorld(world, true);
            if (unloaded) {
                managedWorldNames.remove(worldName);
                lastActivityByWorld.remove(worldName);
            }
        }
    }

    private void bootstrapStarterIsland(World world, IslandState island) {
        int centerX = (int) Math.floor(island.spawnX());
        int centerY = (int) Math.floor(island.spawnY()) - 1;
        int centerZ = (int) Math.floor(island.spawnZ());

        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                int distance = Math.abs(x) + Math.abs(z);
                if (distance > 5) {
                    continue;
                }

                world.getBlockAt(centerX + x, centerY - 1, centerZ + z).setType(Material.DIRT, false);
                Material topMaterial = distance <= 3 ? Material.GRASS_BLOCK : Material.DIRT;
                world.getBlockAt(centerX + x, centerY, centerZ + z).setType(topMaterial, false);
            }
        }

        world.getBlockAt(centerX, centerY + 1, centerZ).setType(Material.OAK_SAPLING, false);
        world.getBlockAt(centerX, centerY, centerZ).setType(Material.GRASS_BLOCK, false);
        world.getBlockAt(centerX, centerY - 1, centerZ).setType(Material.DIRT, false);
    }

    private record WorldLoadResult(World world, boolean newlyCreated) {
    }

    private static final class AspWorldBridge {
        private final JavaPlugin plugin;
        private final Object aspApi;
        private final Object mongoLoader;
        private final Method readWorldMethod;
        private final Method loadWorldMethod;
        private final Method createEmptyWorldMethod;
        private final Method getBukkitWorldMethod;
        private final boolean apiFound;
        private final boolean loaderReady;
        private final String failureReason;

        private AspWorldBridge(
                JavaPlugin plugin,
                Object aspApi,
                Object mongoLoader,
                Method readWorldMethod,
                Method loadWorldMethod,
                Method createEmptyWorldMethod,
                Method getBukkitWorldMethod,
                boolean apiFound,
                boolean loaderReady,
                String failureReason) {
            this.plugin = plugin;
            this.aspApi = aspApi;
            this.mongoLoader = mongoLoader;
            this.readWorldMethod = readWorldMethod;
            this.loadWorldMethod = loadWorldMethod;
            this.createEmptyWorldMethod = createEmptyWorldMethod;
            this.getBukkitWorldMethod = getBukkitWorldMethod;
            this.apiFound = apiFound;
            this.loaderReady = loaderReady;
            this.failureReason = failureReason;
        }

        static AspWorldBridge disabled() {
            return new AspWorldBridge(
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    false,
                    false,
                    "storage-mode is bukkit");
        }

        static AspWorldBridge create(JavaPlugin plugin, String mongoUri, String mongoDatabase, String collection) {
            try {
                Class<?> aspApiClass = Class.forName("com.infernalsuite.asp.api.AdvancedSlimePaperAPI");
                Method instanceMethod = aspApiClass.getMethod("instance");
                Object aspApi = instanceMethod.invoke(null);
                if (aspApi == null) {
                    return new AspWorldBridge(
                            plugin,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            true,
                            false,
                            "AdvancedSlimePaperAPI.instance() returned null");
                }

                Class<?> slimeLoaderClass = Class.forName("com.infernalsuite.asp.api.loaders.SlimeLoader");
                Class<?> slimeWorldClass = Class.forName("com.infernalsuite.asp.api.world.SlimeWorld");
                Class<?> slimeWorldInstanceClass = Class.forName("com.infernalsuite.asp.api.world.SlimeWorldInstance");
                Class<?> slimePropertyMapClass = Class
                        .forName("com.infernalsuite.asp.api.world.properties.SlimePropertyMap");

                Class<?> mongoLoaderClass = Class.forName("com.infernalsuite.asp.loaders.mongo.MongoLoader");
                Object loader = mongoLoaderClass
                        .getConstructor(
                                String.class,
                                String.class,
                                String.class,
                                String.class,
                                String.class,
                                String.class,
                                Integer.class,
                                String.class)
                        .newInstance(
                                mongoDatabase,
                                collection,
                                null,
                                null,
                                null,
                                null,
                                null,
                                mongoUri);

                Method readWorldMethod = aspApiClass.getMethod(
                        "readWorld",
                        slimeLoaderClass,
                        String.class,
                        boolean.class,
                        slimePropertyMapClass);
                Method createEmptyWorldMethod = aspApiClass.getMethod(
                        "createEmptyWorld",
                        String.class,
                        boolean.class,
                        slimePropertyMapClass,
                        slimeLoaderClass);
                Method loadWorldMethod = aspApiClass.getMethod("loadWorld", slimeWorldClass, boolean.class);
                Method getBukkitWorldMethod = slimeWorldInstanceClass.getMethod("getBukkitWorld");

                return new AspWorldBridge(
                        plugin,
                        aspApi,
                        loader,
                        readWorldMethod,
                        loadWorldMethod,
                        createEmptyWorldMethod,
                        getBukkitWorldMethod,
                        true,
                        true,
                        "none");
            } catch (ClassNotFoundException classNotFoundException) {
                return new AspWorldBridge(
                        plugin,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        false,
                        false,
                        "Missing ASP API/loader classes: " + classNotFoundException.getMessage());
            } catch (Exception exception) {
                return new AspWorldBridge(
                        plugin,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        true,
                        false,
                        "ASP bridge initialization failed: " + exception.getMessage());
            }
        }

        boolean available() {
            return aspApi != null && mongoLoader != null;
        }

        boolean apiFound() {
            return apiFound;
        }

        boolean loaderReady() {
            return loaderReady;
        }

        String failureReason() {
            return failureReason;
        }

        WorldLoadResult loadOrCreateWorld(IslandState island) {
            try {
                Object propertyMap = createPropertyMap(island);
                Object slimeWorld;
                boolean created = false;
                try {
                    slimeWorld = readWorldMethod.invoke(
                            aspApi,
                            mongoLoader,
                            island.worldName(),
                            false,
                            propertyMap);
                } catch (InvocationTargetException invocationTargetException) {
                    Throwable cause = invocationTargetException.getTargetException();
                    if (cause != null && cause.getClass().getSimpleName().equals("UnknownWorldException")) {
                        slimeWorld = createEmptyWorldMethod.invoke(
                                aspApi,
                                island.worldName(),
                                false,
                                propertyMap,
                                mongoLoader);
                        created = true;
                    } else {
                        throw invocationTargetException;
                    }
                }

                Object slimeWorldInstance = loadWorldMethod.invoke(aspApi, slimeWorld, true);
                World world = (World) getBukkitWorldMethod.invoke(slimeWorldInstance);
                return new WorldLoadResult(world, created);
            } catch (Exception exception) {
                plugin.getLogger()
                        .warning("ASP failed to load world '" + island.worldName() + "': " + exception.getMessage());
                return new WorldLoadResult(null, false);
            }
        }

        private Object createPropertyMap(IslandState island) throws Exception {
            Class<?> propertyMapClass = Class.forName("com.infernalsuite.asp.api.world.properties.SlimePropertyMap");
            Class<?> slimePropertiesClass = Class.forName("com.infernalsuite.asp.api.world.properties.SlimeProperties");
            Class<?> slimePropertyClass = Class.forName("com.infernalsuite.asp.api.world.properties.SlimeProperty");

            Object map = propertyMapClass.getConstructor().newInstance();
            Method setIntMethod = propertyMapClass.getMethod("setInt", slimePropertyClass, int.class);

            setIntMethod.invoke(map, getProperty(slimePropertiesClass, "SPAWN_X"), (int) Math.floor(island.spawnX()));
            setIntMethod.invoke(map, getProperty(slimePropertiesClass, "SPAWN_Y"), (int) Math.floor(island.spawnY()));
            setIntMethod.invoke(map, getProperty(slimePropertiesClass, "SPAWN_Z"), (int) Math.floor(island.spawnZ()));
            return map;
        }

        private Object getProperty(Class<?> slimePropertiesClass, String fieldName) throws Exception {
            Field field = slimePropertiesClass.getField(fieldName);
            return field.get(null);
        }
    }
}
