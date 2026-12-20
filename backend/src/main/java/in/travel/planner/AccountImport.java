package in.travel.planner;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.*;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

// Offline, opt-in migration for the observed account-only Blob export.
@Component
@Profile("import")
class AccountImport implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AccountImport.class);
    private final UserRepository users;
    private final ObjectMapper json;
    private final Path folder;
    private final int expected;
    private final boolean commit;

    AccountImport(UserRepository users, ObjectMapper json, @Value("${IMPORT_DIRECTORY}") String path,
                  @Value("${IMPORT_COUNT}") int expected, @Value("${IMPORT_COMMIT:false}") boolean commit) {
        this.users = users;
        this.json = json;
        this.folder = Path.of(path);
        this.expected = expected;
        this.commit = commit;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void run(ApplicationArguments args) throws Exception {
        if (users.count() != 0 || expected < 1)
            throw new IllegalStateException("Use an empty staging database and a verified export count.");
        try (var files = Files.list(folder)) {
            for (var file : files.toList()) {
                String name = file.getFileName().toString();
                if (!name.matches("[a-f0-9]{64}[.]json") || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                    throw new IllegalStateException("Unexpected file in export");
                var data = json.readTree(Files.readAllBytes(file));
                if (!data.path("trips").isObject() || !data.path("trips").isEmpty())
                    throw new IllegalStateException("Trip data detected. Stop and migrate trip records before cutover.");
                var account = new User();
                account.name = data.path("name").asText("");
                account.passwordHash = data.path("passwordHash").asText("");
                if (account.name.isBlank() || account.name.length()>80 ||
                    !account.passwordHash.matches("[$]2[aby][$]11[$][./0-9A-Za-z]{53}"))
                    throw new IllegalStateException("Invalid account or unsupported password format");
                account.email = "sha256:" + name.substring(0,64);
                users.save(account);
            }
        }
        if (users.count()!=expected) throw new IllegalStateException("Account count mismatch");
        if (!commit) TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        log.info("Validated {} accounts and zero trips. Commit requested={}", expected, commit);
    }
}
