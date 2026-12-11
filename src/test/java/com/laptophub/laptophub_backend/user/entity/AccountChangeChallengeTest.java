package com.laptophub.laptophub_backend.user.entity;

import com.laptophub.laptophub_backend.user.enums.AccountChangeType;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class AccountChangeChallengeTest {
 private final Instant now=Instant.parse("2026-01-01T00:00:00Z");
 private AccountChangeChallenge create(){return AccountChangeChallenge.create(UUID.randomUUID(),UUID.randomUUID(),AccountChangeType.PHONE_CHANGE,"+94771234567","a".repeat(64),0,now,now.plusSeconds(300));}
 @Test void active(){assertTrue(create().active(now,0));}
 @Test void expires(){assertFalse(create().active(now.plusSeconds(300),0));}
 @Test void versionMismatch(){assertFalse(create().active(now,1));}
 @Test void singleUse(){var c=create();c.consume(now);assertFalse(c.active(now,0));}
 @Test void revoked(){var c=create();c.revoke(now);assertFalse(c.active(now,0));}
 @Test void fiveFailures(){var c=create();for(int i=0;i<5;i++)c.fail(now);assertFalse(c.active(now,0));assertEquals(5,c.getFailedAttempts());}
}
