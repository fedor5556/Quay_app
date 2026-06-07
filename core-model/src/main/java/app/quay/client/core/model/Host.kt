package app.quay.client.core.model

/**
 * A saved SSH destination. [identityId] points at the credential to use;
 * [username] overrides the identity's default user when set. [jumpHostId] is an
 * optional bastion (wired in M3).
 */
data class Host(
    val id: Long = 0,
    val alias: String,
    val hostname: String,
    val port: Int = 22,
    val username: String? = null,
    val identityId: Long? = null,
    val jumpHostId: Long? = null,
)
