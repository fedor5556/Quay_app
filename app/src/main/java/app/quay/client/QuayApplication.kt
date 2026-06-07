package app.quay.client

import android.app.Application

/**
 * Quay application entry point.
 *
 * Deliberately minimal: there is no analytics SDK, no crash reporter, and no
 * network client initialized here. The only outbound connections Quay ever
 * makes are the SSH/SFTP sessions the user explicitly starts.
 */
class QuayApplication : Application()
