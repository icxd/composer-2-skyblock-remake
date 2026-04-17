package dev.icxd.skyblock.profile.objective;

import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.service.ProfileService;

import java.util.Optional;
import java.util.UUID;

public final class ObjectiveService {
    private final ProfileService profileService;
    private final ObjectiveRegistry objectiveRegistry;

    public ObjectiveService(ProfileService profileService, ObjectiveRegistry objectiveRegistry) {
        this.profileService = profileService;
        this.objectiveRegistry = objectiveRegistry;
    }

    public Optional<ObjectiveDefinition> getActiveObjective(UUID playerId) {
        return profileService.getSelectedProfile(playerId)
                .flatMap(profile -> objectiveRegistry.fromKey(profile.activeObjectiveId()));
    }

    public Optional<ObjectiveProgressResult> progressObjective(UUID playerId, ObjectiveId objectiveId) {
        Optional<Profile> profileOpt = profileService.getSelectedProfile(playerId);
        if (profileOpt.isEmpty()) {
            return Optional.empty();
        }

        Profile profile = profileOpt.get();
        Optional<ObjectiveDefinition> activeObjectiveOpt = objectiveRegistry.fromKey(profile.activeObjectiveId());
        Optional<ObjectiveDefinition> targetObjectiveOpt = objectiveRegistry.get(objectiveId);
        if (activeObjectiveOpt.isEmpty()
                || targetObjectiveOpt.isEmpty()
                || activeObjectiveOpt.get().id() != targetObjectiveOpt.get().id()) {
            return Optional.empty();
        }

        profile.completeObjective(objectiveId.key());
        ObjectiveDefinition nextObjective = objectiveRegistry.next(objectiveId);
        if (nextObjective == null) {
            profile.setActiveObjectiveId(null);
            profile.setFlag(ProfileService.FLAG_TUTORIAL_PENDING, false);
        } else {
            profile.setActiveObjectiveId(nextObjective.id().key());
        }
        profileService.saveProfile(profile);

        return Optional.of(new ObjectiveProgressResult(
                profile,
                targetObjectiveOpt.get(),
                nextObjective));
    }

    public record ObjectiveProgressResult(
            Profile profile,
            ObjectiveDefinition completed,
            ObjectiveDefinition nextObjective) {
        public boolean finished() {
            return nextObjective == null;
        }
    }
}
