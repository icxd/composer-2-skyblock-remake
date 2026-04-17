package dev.icxd.skyblock.storage.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import dev.icxd.skyblock.profile.model.Profile;
import dev.icxd.skyblock.profile.repository.ProfileRepository;
import dev.icxd.skyblock.storage.serde.ProfileSerde;
import org.bson.Document;

import java.util.Optional;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;

public final class MongoProfileRepository implements ProfileRepository {
    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<Document> collection;

    public MongoProfileRepository(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    @Override
    public Optional<Profile> findById(UUID profileId) {
        Document profileDocument = collection.find(eq("_id", profileId.toString())).first();
        if (profileDocument == null) {
            return Optional.empty();
        }
        return Optional.of(ProfileSerde.profileFromDocument(profileDocument));
    }

    @Override
    public Profile save(Profile profile) {
        Document document = ProfileSerde.toDocument(profile);
        collection.replaceOne(eq("_id", profile.profileId().toString()), document, UPSERT);
        return profile;
    }
}
