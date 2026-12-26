package app.together.shared

import app.together.shared.model.Couple
import app.together.shared.model.CoupleStatus
import app.together.shared.model.CoupleUnlink
import app.together.shared.model.Event
import app.together.shared.model.EventPage
import app.together.shared.model.EventPost
import app.together.shared.model.Health
import app.together.shared.model.InviteAcceptance
import app.together.shared.model.InviteCreated
import app.together.shared.model.InvitePreview
import app.together.shared.model.InvitePreviewRequest
import app.together.shared.model.Partner
import app.together.shared.model.Platform
import app.together.shared.model.Problem
import app.together.shared.model.Profile
import app.together.shared.model.ProfileSave
import app.together.shared.model.PushTokenRegistration
import app.together.shared.model.UnlinkStatus
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlin.test.Test
import kotlin.test.assertEquals

// Each model must read and write exactly the JSON that specs/openapi.yaml describes.
class WireFormatTest {
    private val key = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="
    private val wrapped = "AQIDBAUGBwgJCgsMDQ4PEBESExQVFhcYGRobHB0eHyA="

    private inline fun <reified T> assertWire(value: T, json: String) {
        assertEquals(Json.parseToJsonElement(json), Json.encodeToJsonElement<T>(value))
        assertEquals(value, Json.decodeFromString<T>(json))
    }

    @Test
    fun api083ProfileSave() = assertWire(
        ProfileSave(isAdult = true, consentVersion = "2026-12-26", displayName = "Sam", publicKey = key),
        """{"isAdult":true,"consentVersion":"2026-12-26","displayName":"Sam","publicKey":"$key"}""",
    )

    @Test
    fun api083ProfileWithALinkedCoupleAndADeletedPartner() = assertWire(
        Profile(
            displayName = "Sam",
            publicKey = key,
            couples = listOf(
                Couple(
                    id = "8f0c2c56-6a0e-4b8e-9d4c-2b1e2f3a4b5c",
                    status = CoupleStatus.linked,
                    memberId = "11111111-1111-4111-8111-111111111111",
                    wrappedKey = wrapped,
                    partner = Partner("22222222-2222-4222-8222-222222222222", "Alex", key),
                ),
                Couple(
                    id = "9f0c2c56-6a0e-4b8e-9d4c-2b1e2f3a4b5c",
                    status = CoupleStatus.unlinked,
                    memberId = "33333333-3333-4333-8333-333333333333",
                    wrappedKey = wrapped,
                    partner = Partner("44444444-4444-4444-8444-444444444444", null, null),
                ),
            ),
        ),
        """
        {"displayName":"Sam","publicKey":"$key","couples":[
          {"id":"8f0c2c56-6a0e-4b8e-9d4c-2b1e2f3a4b5c","status":"linked",
           "memberId":"11111111-1111-4111-8111-111111111111","wrappedKey":"$wrapped",
           "partner":{"memberId":"22222222-2222-4222-8222-222222222222","displayName":"Alex","publicKey":"$key"}},
          {"id":"9f0c2c56-6a0e-4b8e-9d4c-2b1e2f3a4b5c","status":"unlinked",
           "memberId":"33333333-3333-4333-8333-333333333333","wrappedKey":"$wrapped",
           "partner":{"memberId":"44444444-4444-4444-8444-444444444444","displayName":null,"publicKey":null}}]}
        """,
    )

    @Test
    fun api083PushTokenRegistration() {
        assertWire(PushTokenRegistration("abc:DEF_123-x", Platform.ios), """{"token":"abc:DEF_123-x","platform":"ios"}""")
        assertWire(PushTokenRegistration("t", Platform.android), """{"token":"t","platform":"android"}""")
    }

    @Test
    fun api083Invites() {
        assertWire(InviteCreated("7K3M9Q", "2026-12-28T10:00:00Z"), """{"code":"7K3M9Q","expiresAt":"2026-12-28T10:00:00Z"}""")
        assertWire(InvitePreviewRequest("7K3M9Q"), """{"code":"7K3M9Q"}""")
        assertWire(InvitePreview("Alex", key), """{"displayName":"Alex","publicKey":"$key"}""")
        assertWire(
            InviteAcceptance("7K3M9Q", key, wrapped, key, wrapped),
            """{"inviteCode":"7K3M9Q","inviterPublicKey":"$key","inviterWrappedKey":"$wrapped",
                "acceptorPublicKey":"$key","acceptorWrappedKey":"$wrapped"}""",
        )
    }

    @Test
    fun api083Health() {
        assertWire(Health(Health.Status.UP), """{"status":"UP"}""")
        assertWire(Health(Health.Status.DOWN), """{"status":"DOWN"}""")
    }

    @Test
    fun api083Unlink() = assertWire(CoupleUnlink(UnlinkStatus.unlinked), """{"status":"unlinked"}""")

    @Test
    fun api083Events() {
        val event = Event(
            eventId = "0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
            sequence = Long.MAX_VALUE,
            authorMemberId = "11111111-1111-4111-8111-111111111111",
            createdAt = "2026-12-26T13:00:00.123Z",
            ciphertext = wrapped,
            deletedEventId = null,
        )
        assertWire(
            EventPost("0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d", wrapped),
            """{"eventId":"0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d","ciphertext":"$wrapped"}""",
        )
        assertWire(
            EventPage(listOf(event), hasMore = false, cursor = Long.MAX_VALUE),
            """{"events":[{"eventId":"0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d","sequence":9223372036854775807,
                "authorMemberId":"11111111-1111-4111-8111-111111111111","createdAt":"2026-12-26T13:00:00.123Z",
                "ciphertext":"$wrapped","deletedEventId":null}],"hasMore":false,"cursor":9223372036854775807}""",
        )
        assertWire(EventPage(emptyList(), hasMore = false, cursor = 7), """{"events":[],"hasMore":false,"cursor":7}""")
    }

    // A deletion marker carries no ciphertext and names the entry it erases.
    @Test
    fun api083DeletionMarker() = assertWire(
        Event(
            eventId = "5a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
            sequence = 8,
            authorMemberId = "11111111-1111-4111-8111-111111111111",
            createdAt = "2026-12-26T14:00:00Z",
            ciphertext = null,
            deletedEventId = "0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d",
        ),
        """{"eventId":"5a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d","sequence":8,
            "authorMemberId":"11111111-1111-4111-8111-111111111111","createdAt":"2026-12-26T14:00:00Z",
            "ciphertext":null,"deletedEventId":"0a1b2c3d-4e5f-4a6b-8c7d-9e0f1a2b3c4d"}""",
    )

    @Test
    fun api083EveryFieldIsRequiredExceptProblemDetails() {
        val serializers: List<KSerializer<*>> = listOf(
            ProfileSave.serializer(), Profile.serializer(), Couple.serializer(), Partner.serializer(),
            PushTokenRegistration.serializer(), InviteCreated.serializer(), InvitePreviewRequest.serializer(),
            InvitePreview.serializer(),
            InviteAcceptance.serializer(), CoupleUnlink.serializer(), EventPost.serializer(), Event.serializer(),
            EventPage.serializer(), Problem.serializer(), Health.serializer(),
        )
        val optional = serializers.flatMap { serializer ->
            val descriptor = serializer.descriptor
            (0 until descriptor.elementsCount)
                .filter { descriptor.isElementOptional(it) }
                .map { "${descriptor.serialName.substringAfterLast('.')}.${descriptor.getElementName(it)}" }
        }
        assertEquals(listOf("Problem.type", "Problem.title", "Problem.status", "Problem.detail", "Problem.instance"), optional)
    }

    @Test
    fun api083ProblemNeedsOnlyItsCode() {
        assertEquals(Problem(code = "api.invite.gone"), Json.decodeFromString<Problem>("""{"code":"api.invite.gone"}"""))
        assertEquals(
            Problem(code = "api.unavailable", type = "urn:together:problem:api.unavailable", title = "Service Unavailable", status = 503, instance = "/v1/me"),
            Json.decodeFromString<Problem>(
                """{"type":"urn:together:problem:api.unavailable","title":"Service Unavailable","status":503,"instance":"/v1/me","code":"api.unavailable"}""",
            ),
        )
    }

    // The contract lets an error carry members beyond its code (RFC 9457), so errors are read leniently.
    @Test
    fun api083ProblemWithExtraMembersIsReadLeniently() {
        val lenient = Json { ignoreUnknownKeys = true }
        assertEquals(
            Problem(code = "api.unavailable"),
            lenient.decodeFromString<Problem>("""{"code":"api.unavailable","retryable":true}"""),
        )
    }
}
