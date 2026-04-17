package dev.icxd.skyblock.storage.mongo;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.ReplaceOptions;
import dev.icxd.skyblock.profile.model.Account;
import dev.icxd.skyblock.profile.repository.AccountRepository;
import dev.icxd.skyblock.storage.serde.ProfileSerde;
import org.bson.Document;

import java.util.Optional;
import java.util.UUID;

import static com.mongodb.client.model.Filters.eq;

public final class MongoAccountRepository implements AccountRepository {
    private static final ReplaceOptions UPSERT = new ReplaceOptions().upsert(true);

    private final MongoCollection<Document> collection;

    public MongoAccountRepository(MongoCollection<Document> collection) {
        this.collection = collection;
    }

    @Override
    public Optional<Account> findByPlayerId(UUID playerId) {
        Document accountDocument = collection.find(eq("_id", playerId.toString())).first();
        if (accountDocument == null) {
            return Optional.empty();
        }
        return Optional.of(ProfileSerde.accountFromDocument(accountDocument));
    }

    @Override
    public Account save(Account account) {
        Document document = ProfileSerde.toDocument(account);
        collection.replaceOne(eq("_id", account.playerId().toString()), document, UPSERT);
        return account;
    }
}
