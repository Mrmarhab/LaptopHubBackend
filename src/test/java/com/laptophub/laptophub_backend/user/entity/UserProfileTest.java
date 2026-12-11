package com.laptophub.laptophub_backend.user.entity;

import com.laptophub.laptophub_backend.exception.BadRequestException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UserProfileTest {

    private UUID accountId;

    @BeforeEach
    void setUp() {

        accountId = UUID.randomUUID();
    }

    // ======================================================
    // TEST 01 — CREATE VALID PROFILE
    // ======================================================

    @Test
    void shouldCreateValidProfile() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Mohamed",
                "Ahmed"
        );

        assertNotNull(profile);

        assertEquals(
                accountId,
                profile.getUserAccountId()
        );

        assertEquals(
                "Mohamed",
                profile.getFirstName()
        );

        assertEquals(
                "Ahmed",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 02 — NORMALIZE NAMES
    // ======================================================

    @Test
    void shouldNormalizeNames() {

        UserProfile profile = UserProfile.create(
                accountId,
                "  Mohamed  ",
                "  Ahmed  "
        );

        assertEquals(
                "Mohamed",
                profile.getFirstName()
        );

        assertEquals(
                "Ahmed",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 03 — FULL NAME
    // ======================================================

    @Test
    void shouldReturnFullName() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Mohamed",
                "Ahmed"
        );

        assertEquals(
                "Mohamed Ahmed",
                profile.getFullName()
        );
    }

    // ======================================================
    // TEST 04 — UPDATE PROFILE
    // ======================================================

    @Test
    void shouldUpdateProfile() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Mohamed",
                "Ahmed"
        );

        profile.updateProfile(
                "Abdul",
                "Rahman"
        );

        assertEquals(
                "Abdul",
                profile.getFirstName()
        );

        assertEquals(
                "Rahman",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 05 — ACCOUNT OWNERSHIP
    // ======================================================

    @Test
    void shouldPreserveAccountOwnershipAfterUpdate() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Mohamed",
                "Ahmed"
        );

        profile.updateProfile(
                "Abdul",
                "Rahman"
        );

        assertEquals(
                accountId,
                profile.getUserAccountId()
        );
    }

    // ======================================================
    // TEST 06 — NULL ACCOUNT ID
    // ======================================================

    @Test
    void shouldRejectNullAccountId() {

        assertThrows(
                NullPointerException.class,
                () -> UserProfile.create(
                        null,
                        "Mohamed",
                        "Ahmed"
                )
        );
    }

    // ======================================================
    // TEST 07 — NULL FIRST NAME
    // ======================================================

    @Test
    void shouldRejectNullFirstName() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        null,
                        "Ahmed"
                )
        );
    }

    // ======================================================
    // TEST 08 — NULL LAST NAME
    // ======================================================

    @Test
    void shouldRejectNullLastName() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "Mohamed",
                        null
                )
        );
    }

    // ======================================================
    // TEST 09 — BLANK FIRST NAME
    // ======================================================

    @Test
    void shouldRejectBlankFirstName() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "   ",
                        "Ahmed"
                )
        );
    }

    // ======================================================
    // TEST 10 — BLANK LAST NAME
    // ======================================================

    @Test
    void shouldRejectBlankLastName() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "Mohamed",
                        "   "
                )
        );
    }

    // ======================================================
    // TEST 11 — SHORT FIRST NAME
    // ======================================================

    @Test
    void shouldRejectShortFirstName() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "A",
                        "Ahmed"
                )
        );
    }

    // ======================================================
    // TEST 12 — SHORT LAST NAME
    // ======================================================

    @Test
    void shouldRejectShortLastName() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "Mohamed",
                        "A"
                )
        );
    }

    // ======================================================
    // TEST 13 — FIRST NAME MAXIMUM LENGTH
    // ======================================================

    @Test
    void shouldRejectFirstNameOverMaximumLength() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "A".repeat(101),
                        "Ahmed"
                )
        );
    }

    // ======================================================
    // TEST 14 — LAST NAME MAXIMUM LENGTH
    // ======================================================

    @Test
    void shouldRejectLastNameOverMaximumLength() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "Mohamed",
                        "A".repeat(101)
                )
        );
    }

    // ======================================================
    // TEST 15 — ACCEPT MINIMUM LENGTH
    // ======================================================

    @Test
    void shouldAcceptMinimumLengthNames() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Al",
                "Ra"
        );

        assertEquals(
                "Al",
                profile.getFirstName()
        );

        assertEquals(
                "Ra",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 16 — ACCEPT MAXIMUM LENGTH
    // ======================================================

    @Test
    void shouldAcceptMaximumLengthNames() {

        String maximumName = "A".repeat(100);

        UserProfile profile = UserProfile.create(
                accountId,
                maximumName,
                maximumName
        );

        assertEquals(
                100,
                profile.getFirstName().length()
        );

        assertEquals(
                100,
                profile.getLastName().length()
        );
    }

    // ======================================================
    // TEST 17 — TAMIL NAME SUPPORT
    // ======================================================

    @Test
    void shouldAcceptTamilNames() {

        UserProfile profile = UserProfile.create(
                accountId,
                "அருண்",
                "குமார்"
        );

        assertEquals(
                "அருண்",
                profile.getFirstName()
        );

        assertEquals(
                "குமார்",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 18 — SINHALA NAME SUPPORT
    // ======================================================

    @Test
    void shouldAcceptSinhalaNames() {

        UserProfile profile = UserProfile.create(
                accountId,
                "නිමල්",
                "පෙරේරා"
        );

        assertEquals(
                "නිමල්",
                profile.getFirstName()
        );

        assertEquals(
                "පෙරේරා",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 19 — HYPHENS AND APOSTROPHES
    // ======================================================

    @Test
    void shouldAcceptHyphensAndApostrophes() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Anne-Marie",
                "O'Connor"
        );

        assertEquals(
                "Anne-Marie",
                profile.getFirstName()
        );

        assertEquals(
                "O'Connor",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 20 — CONTROL CHARACTER REJECTION
    // ======================================================

    @Test
    void shouldRejectControlCharacters() {

        assertThrows(
                BadRequestException.class,
                () -> UserProfile.create(
                        accountId,
                        "Mohamed\nAhmed",
                        "Rahman"
                )
        );
    }

    // ======================================================
    // TEST 21 — ATOMIC PROFILE UPDATE
    // ======================================================

    @Test
    void shouldNotPartiallyUpdateProfileWhenValidationFails() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Mohamed",
                "Ahmed"
        );

        assertThrows(
                BadRequestException.class,
                () -> profile.updateProfile(
                        "Abdul",
                        " "
                )
        );

        assertEquals(
                "Mohamed",
                profile.getFirstName()
        );

        assertEquals(
                "Ahmed",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 22 — NORMALIZE DURING UPDATE
    // ======================================================

    @Test
    void shouldNormalizeNamesDuringUpdate() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Mohamed",
                "Ahmed"
        );

        profile.updateProfile(
                "  Abdul  ",
                "  Rahman  "
        );

        assertEquals(
                "Abdul",
                profile.getFirstName()
        );

        assertEquals(
                "Rahman",
                profile.getLastName()
        );
    }

    // ======================================================
    // TEST 23 — JPA ID GENERATION
    // ======================================================

    @Test
    void shouldLeaveIdForJpaGeneration() {

        UserProfile profile = UserProfile.create(
                accountId,
                "Mohamed",
                "Ahmed"
        );

        assertNull(profile.getId());
    }
}