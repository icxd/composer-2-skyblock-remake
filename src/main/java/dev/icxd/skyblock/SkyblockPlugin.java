package dev.icxd.skyblock;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import dev.icxd.skyblock.island.IslandWorldManager;
import dev.icxd.skyblock.player.PlayerJoinListener;
import dev.icxd.skyblock.player.CombatTagTracker;
import dev.icxd.skyblock.player.BreakLogObjectiveProgressHandler;
import dev.icxd.skyblock.player.CraftCraftingTableObjectiveProgressHandler;
import dev.icxd.skyblock.player.CraftWoodenPickaxeObjectiveProgressHandler;
import dev.icxd.skyblock.player.ObjectiveProgressHandler;
import dev.icxd.skyblock.player.ObjectiveProgressListener;
import dev.icxd.skyblock.player.RankChatListener;
import dev.icxd.skyblock.profile.command.ProfileCommand;
import dev.icxd.skyblock.profile.objective.ObjectiveRegistry;
import dev.icxd.skyblock.profile.objective.ObjectiveService;
import dev.icxd.skyblock.profile.repository.AccountRepository;
import dev.icxd.skyblock.profile.repository.ProfileRepository;
import dev.icxd.skyblock.profile.service.ProfileService;
import dev.icxd.skyblock.storage.mongo.MongoAccountRepository;
import dev.icxd.skyblock.storage.mongo.MongoProfileRepository;
import dev.icxd.skyblock.storage.redis.CachedAccountRepository;
import dev.icxd.skyblock.storage.redis.CachedProfileRepository;
import org.bukkit.plugin.java.JavaPlugin;
import redis.clients.jedis.JedisPooled;

import java.util.List;

public final class SkyblockPlugin extends JavaPlugin {
    private MongoClient mongoClient;
    private JedisPooled redisClient;
    private ProfileService profileService;
    private IslandWorldManager islandWorldManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        String mongoUri = getConfig().getString("mongo.uri");
        String mongoDatabaseName = getConfig().getString("mongo.database");
        String redisHost = getConfig().getString("redis.host");
        int redisPort = getConfig().getInt("redis.port");
        String redisPassword = getConfig().getString("redis.password");
        int cacheTtlSeconds = getConfig().getInt("cache.ttl-seconds");
        String defaultProfileName = getConfig().getString("onboarding.default-profile-name", "Apple");
        String defaultIslandTemplate = getConfig().getString("onboarding.default-island-template", "starter");
        int profileSwitchCooldownSeconds = getConfig().getInt("profile-switch.cooldown-seconds", 5);
        long combatTagSeconds = getConfig().getLong("profile-switch.combat-tag-seconds", 15L);
        long islandIdleUnloadSeconds = getConfig().getLong("islands.idle-unload-seconds", 300L);
        long islandUnloadCheckSeconds = getConfig().getLong("islands.unload-check-seconds", 30L);
        String islandStorageModeRaw = getConfig().getString("islands.storage-mode", "bukkit");
        String aspMongoCollection = getConfig().getString("islands.asp-mongo-collection", "slime_worlds");

        if (mongoUri == null || mongoDatabaseName == null || redisHost == null) {
            throw new IllegalStateException("Database settings are missing in config.yml");
        }

        this.mongoClient = MongoClients.create(mongoUri);
        MongoDatabase database = mongoClient.getDatabase(mongoDatabaseName);
        this.redisClient = createRedisClient(redisHost, redisPort, redisPassword);

        AccountRepository accountRepository = new CachedAccountRepository(
                new MongoAccountRepository(database.getCollection("accounts")),
                redisClient,
                cacheTtlSeconds);
        ProfileRepository profileRepository = new CachedProfileRepository(
                new MongoProfileRepository(database.getCollection("profiles")),
                redisClient,
                cacheTtlSeconds);

        ObjectiveRegistry objectiveRegistry = ObjectiveRegistry.starterObjectives();
        this.profileService = new ProfileService(accountRepository, profileRepository, objectiveRegistry);
        IslandWorldManager.StorageMode storageMode = parseStorageMode(islandStorageModeRaw);
        this.islandWorldManager = new IslandWorldManager(
                this,
                storageMode,
                mongoUri,
                mongoDatabaseName,
                aspMongoCollection,
                islandIdleUnloadSeconds,
                islandUnloadCheckSeconds);
        this.islandWorldManager.start();
        this.islandWorldManager.logStartupHealth();
        CombatTagTracker combatTagTracker = new CombatTagTracker(combatTagSeconds);
        getServer().getPluginManager().registerEvents(
                new PlayerJoinListener(this, profileService, islandWorldManager, defaultProfileName,
                        defaultIslandTemplate),
                this);
        getServer().getPluginManager().registerEvents(
                combatTagTracker,
                this);
        getServer().getPluginManager().registerEvents(
                new RankChatListener(profileService),
                this);
        ObjectiveService objectiveService = new ObjectiveService(profileService, objectiveRegistry);
        List<ObjectiveProgressHandler> objectiveHandlers = List.of(
                new BreakLogObjectiveProgressHandler(),
                new CraftCraftingTableObjectiveProgressHandler(),
                new CraftWoodenPickaxeObjectiveProgressHandler());
        getServer().getPluginManager().registerEvents(
                new ObjectiveProgressListener(this, objectiveService, objectiveHandlers),
                this);
        ProfileCommand profileCommand = new ProfileCommand(
                this,
                profileService,
                islandWorldManager,
                combatTagTracker,
                defaultIslandTemplate,
                profileSwitchCooldownSeconds);
        if (getCommand("profile") == null) {
            throw new IllegalStateException("profile command missing from plugin.yml");
        }
        getCommand("profile").setExecutor(profileCommand);
        getCommand("profile").setTabCompleter(profileCommand);
        getLogger().info("Skyblock plugin enabled with MongoDB + Redis.");
    }

    @Override
    public void onDisable() {
        if (islandWorldManager != null) {
            islandWorldManager.shutdown();
        }
        if (redisClient != null) {
            redisClient.close();
        }
        if (mongoClient != null) {
            mongoClient.close();
        }
        getLogger().info("Skyblock plugin disabled.");
    }

    public ProfileService profileService() {
        if (profileService == null) {
            throw new IllegalStateException("ProfileService not available before plugin enable");
        }
        return profileService;
    }

    private JedisPooled createRedisClient(String host, int port, String password) {
        if (password == null || password.isBlank()) {
            return new JedisPooled(host, port);
        }
        return new JedisPooled(host, port, null, password);
    }

    private IslandWorldManager.StorageMode parseStorageMode(String rawMode) {
        if (rawMode == null) {
            return IslandWorldManager.StorageMode.BUKKIT;
        }
        try {
            return IslandWorldManager.StorageMode.valueOf(rawMode.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            getLogger().warning("Unknown islands.storage-mode '" + rawMode + "', defaulting to bukkit.");
            return IslandWorldManager.StorageMode.BUKKIT;
        }
    }
}
