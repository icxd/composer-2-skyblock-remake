package dev.icxd.skyblock.profile.service;

import dev.icxd.skyblock.profile.model.Account;
import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.model.ProfileType;
import dev.icxd.skyblock.profile.model.SkyblockRank;
import dev.icxd.skyblock.profile.objective.ObjectiveId;
import dev.icxd.skyblock.profile.objective.ObjectiveRegistry;
import dev.icxd.skyblock.profile.objective.ObjectiveService;
import dev.icxd.skyblock.profile.repository.InMemoryAccountRepository;
import dev.icxd.skyblock.profile.repository.InMemoryProfileRepository;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileServiceTest {

        private static final ObjectiveRegistry TEST_OBJECTIVES = ObjectiveRegistry.starterObjectives();

        @Test
        void createsProfileAndSelectsItForOwner() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID owner = UUID.randomUUID();
                Profile created = service.createProfile(owner, "Apple", "starter");
                Account ownerAccount = service.getOrCreateAccount(owner);

                assertNotNull(created.profileId());
                assertEquals(ProfileService.PROFILE_SCHEMA_VERSION, created.schemaVersion());
                assertEquals(created.profileId(), ownerAccount.selectedProfileId());
                assertTrue(created.getMember(owner).isPresent());
                assertTrue(created.hasFlag(ProfileService.FLAG_TUTORIAL_PENDING));
                assertEquals(TEST_OBJECTIVES.first().id().key(), created.activeObjectiveId());
        }

        @Test
        void ownerCanInviteCoopMember() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID owner = UUID.randomUUID();
                UUID target = UUID.randomUUID();
                Profile created = service.createProfile(owner, "Banana", "starter");

                service.inviteCoopMember(created.profileId(), owner, target);

                assertTrue(service.getOrCreateAccount(target).profileIds().contains(created.profileId()));
        }

        @Test
        void firstJoinCreatesProfileAndMarksTutorialPending() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID playerId = UUID.randomUUID();
                ProfileService.JoinInitializationResult result = service.initializeProfileForJoin(
                                playerId,
                                "Apple",
                                "starter");

                assertTrue(result.createdNewProfile());
                assertTrue(result.profile().hasFlag(ProfileService.FLAG_TUTORIAL_PENDING));
                assertEquals(result.profile().profileId(), service.getOrCreateAccount(playerId).selectedProfileId());
        }

        @Test
        void existingJoinDoesNotCreateAnotherProfile() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID playerId = UUID.randomUUID();
                Profile created = service.createProfile(playerId, "Apple", "starter");
                ProfileService.JoinInitializationResult result = service.initializeProfileForJoin(
                                playerId,
                                "Apple",
                                "starter");

                assertFalse(result.createdNewProfile());
                assertEquals(created.profileId(), result.profile().profileId());
        }

        @Test
        void getProfilesReturnsOwnedProfiles() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID playerId = UUID.randomUUID();
                service.createProfile(playerId, "Apple", "starter");
                service.createProfile(playerId, "Banana", "starter");

                assertEquals(2, service.getProfiles(playerId).size());
        }

        @Test
        void defaultRankCannotExceedProfileLimit() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID playerId = UUID.randomUUID();
                service.createProfile(playerId, "One", "starter");
                service.createProfile(playerId, "Two", "starter");

                assertThrows(IllegalStateException.class, () -> service.createProfile(playerId, "Three", "starter"));
        }

        @Test
        void higherRankCanCreateMoreProfiles() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID playerId = UUID.randomUUID();
                service.setRank(playerId, SkyblockRank.MVP_PLUS_PLUS);
                service.createProfile(playerId, "One", "starter");
                service.createProfile(playerId, "Two", "starter");
                service.createProfile(playerId, "Three", "starter");

                assertEquals(3, service.getProfiles(playerId).size());
        }

        @Test
        void ironmanProfileHasRestrictions() {
                ProfileService service = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);

                UUID playerId = UUID.randomUUID();
                service.setRank(playerId, SkyblockRank.MVP_PLUS_PLUS);
                Profile profile = service.createProfile(playerId, "Iron", "starter", ProfileType.IRONMAN);

                assertEquals(ProfileType.IRONMAN, profile.profileType());
                assertFalse(profile.canTrade());
                assertFalse(profile.canUseAuctionHouse());
                assertFalse(profile.canUseBazaar());
        }

        @Test
        void objectiveProgressAdvancesToNextObjective() {
                ProfileService profileService = new ProfileService(
                                new InMemoryAccountRepository(),
                                new InMemoryProfileRepository(),
                                TEST_OBJECTIVES);
                ObjectiveService objectiveService = new ObjectiveService(profileService, TEST_OBJECTIVES);

                UUID playerId = UUID.randomUUID();
                profileService.createProfile(playerId, "Obj", "starter");
                ObjectiveService.ObjectiveProgressResult result = objectiveService
                                .progressObjective(playerId, ObjectiveId.BREAK_LOG)
                                .orElseThrow();

                assertEquals(ObjectiveId.BREAK_LOG, result.completed().id());
                assertEquals(ObjectiveId.CRAFT_TABLE, result.nextObjective().id());
                assertEquals(ObjectiveId.CRAFT_TABLE.key(), result.profile().activeObjectiveId());
        }
}
