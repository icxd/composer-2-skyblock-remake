package dev.icxd.skyblock.profile.service;

import dev.icxd.skyblock.profile.model.Account;
import dev.icxd.skyblock.profile.model.IslandState;
import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.model.ProfileMember;
import dev.icxd.skyblock.profile.model.ProfileRole;
import dev.icxd.skyblock.profile.model.ProfileType;
import dev.icxd.skyblock.profile.model.SkyblockRank;
import dev.icxd.skyblock.profile.objective.ObjectiveRegistry;
import dev.icxd.skyblock.profile.repository.AccountRepository;
import dev.icxd.skyblock.profile.repository.ProfileRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class ProfileService {
    public static final int PROFILE_SCHEMA_VERSION = 1;
    public static final String FLAG_TUTORIAL_PENDING = "tutorial.pending";

    private final AccountRepository accountRepository;
    private final ProfileRepository profileRepository;
    private final ObjectiveRegistry objectiveRegistry;

    public ProfileService(
            AccountRepository accountRepository,
            ProfileRepository profileRepository,
            ObjectiveRegistry objectiveRegistry) {
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
        this.objectiveRegistry = objectiveRegistry;
    }

    public Account getOrCreateAccount(UUID playerId) {
        return accountRepository.findByPlayerId(playerId)
                .orElseGet(() -> accountRepository.save(new Account(playerId)));
    }

    public List<Profile> getProfiles(UUID playerId) {
        Account account = getOrCreateAccount(playerId);
        List<Profile> profiles = new ArrayList<>();
        for (UUID profileId : account.profileIds()) {
            profileRepository.findById(profileId).ifPresent(profiles::add);
        }
        return profiles;
    }

    public Profile createProfile(UUID ownerPlayerId, String cuteName, String islandTemplate) {
        return createProfile(ownerPlayerId, cuteName, islandTemplate, ProfileType.NORMAL);
    }

    public Profile createProfile(UUID ownerPlayerId, String cuteName, String islandTemplate, ProfileType profileType) {
        validateCuteName(cuteName);

        Account ownerAccount = getOrCreateAccount(ownerPlayerId);
        int maxProfiles = ownerAccount.rank().maxProfiles();
        if (ownerAccount.profileIds().size() >= maxProfiles) {
            throw new IllegalStateException("Profile slot limit reached for rank " + ownerAccount.rank().name());
        }
        UUID profileId = UUID.randomUUID();
        UUID islandId = UUID.randomUUID();

        IslandState island = new IslandState(
                islandId,
                islandTemplate,
                System.nanoTime(),
                "island_" + islandId,
                0.5D,
                100.0D,
                0.5D,
                0.0F,
                0.0F);

        ProfileMember ownerMember = new ProfileMember(ownerPlayerId, ProfileRole.OWNER);
        Profile profile = new Profile(profileId, cuteName, profileType, PROFILE_SCHEMA_VERSION, island, ownerMember);
        profile.setFlag(FLAG_TUTORIAL_PENDING, true);
        profile.setActiveObjectiveId(objectiveRegistry.first().id().key());

        profileRepository.save(profile);
        ownerAccount.addProfile(profileId);
        ownerAccount.selectProfile(profileId);
        accountRepository.save(ownerAccount);

        return profile;
    }

    public SkyblockRank setRank(UUID playerId, SkyblockRank rank) {
        Account account = getOrCreateAccount(playerId);
        account.setRank(rank);
        accountRepository.save(account);
        return rank;
    }

    public Profile saveProfile(Profile profile) {
        return profileRepository.save(profile);
    }

    public Optional<Profile> getSelectedProfile(UUID playerId) {
        Optional<Account> accountOpt = accountRepository.findByPlayerId(playerId);
        if (accountOpt.isEmpty() || accountOpt.get().selectedProfileId() == null) {
            return Optional.empty();
        }
        return profileRepository.findById(accountOpt.get().selectedProfileId());
    }

    public SelectProfileResult selectProfile(UUID playerId, UUID profileId) {
        Account account = getOrCreateAccount(playerId);
        account.selectProfile(profileId);
        accountRepository.save(account);
        Profile selected = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalStateException("Selected profile could not be loaded"));
        return new SelectProfileResult(
                selected,
                "&aYour profile was changed to: &e" + selected.cuteName(),
                "&8Profile ID: " + selected.profileId());
    }

    public void inviteCoopMember(UUID profileId, UUID actorPlayerId, UUID targetPlayerId) {
        Profile profile = profileRepository.findById(profileId)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found"));

        ProfileMember actor = profile.getMember(actorPlayerId)
                .orElseThrow(() -> new IllegalArgumentException("Actor is not in this profile"));
        if (actor.role() != ProfileRole.OWNER) {
            throw new IllegalArgumentException("Only owner can add members");
        }

        ProfileMember newMember = new ProfileMember(targetPlayerId, ProfileRole.MEMBER);
        profile.addMember(newMember);
        profileRepository.save(profile);

        Account targetAccount = getOrCreateAccount(targetPlayerId);
        targetAccount.addProfile(profileId);
        accountRepository.save(targetAccount);
    }

    public JoinInitializationResult initializeProfileForJoin(
            UUID playerId,
            String defaultProfileName,
            String defaultIslandTemplate) {
        Account account = getOrCreateAccount(playerId);
        if (account.profileIds().isEmpty()) {
            Profile created = createProfile(playerId, defaultProfileName, defaultIslandTemplate);
            return new JoinInitializationResult(created, true);
        }

        Profile selected = resolveSelectedProfile(account).orElseGet(() -> {
            Profile created = createProfile(playerId, defaultProfileName, defaultIslandTemplate);
            return created;
        });
        return new JoinInitializationResult(selected, false);
    }

    private Optional<Profile> resolveSelectedProfile(Account account) {
        if (account.selectedProfileId() != null) {
            Optional<Profile> selectedProfile = profileRepository.findById(account.selectedProfileId());
            if (selectedProfile.isPresent()) {
                return selectedProfile;
            }
        }

        for (UUID candidateId : account.profileIds()) {
            Optional<Profile> candidate = profileRepository.findById(candidateId);
            if (candidate.isPresent()) {
                account.selectProfile(candidateId);
                accountRepository.save(account);
                return candidate;
            }
        }
        return Optional.empty();
    }

    private void validateCuteName(String cuteName) {
        if (cuteName == null || cuteName.isBlank()) {
            throw new IllegalArgumentException("Profile name is required");
        }
        if (cuteName.length() > 32) {
            throw new IllegalArgumentException("Profile name must be 32 chars or less");
        }
    }

    public record JoinInitializationResult(Profile profile, boolean createdNewProfile) {
    }

    public record SelectProfileResult(Profile profile, String changedLine, String profileIdLine) {
    }
}
