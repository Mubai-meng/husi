package com.fr.husi.di

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.fr.husi.bg.BrowserNotificationClient
import com.fr.husi.bg.RemoteNotificationWatcher
import com.fr.husi.database.RemoteServerStore
import com.fr.husi.proto.daemon.Version
import com.fr.husi.remote.RemoteClient
import com.fr.husi.remote.RemoteState
import com.fr.husi.repository.Repository
import com.fr.husi.repository.WebRepository
import com.fr.husi.tailscale.RemoteSshSessions
import com.fr.husi.test.FakeBrowserNotificationClient
import com.fr.husi.test.FakeRemoteClient
import com.fr.husi.test.FakeRemoteServerStore
import com.fr.husi.ui.MainScreenScope
import com.fr.husi.ui.dashboard.DashboardNoticeTracker
import com.fr.husi.ui.remote.RemoteServerEditor
import com.fr.husi.ui.remote.RemoteServerTestState
import com.fr.husi.ui.tools.BackupViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class RemoteApplicationModuleTest {
    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `scoped editor saves and tests current text field state with the shared remote client`() = runTest {
        val client = FakeClient()
        val serverStore = FakeRemoteServerStore()
        val notificationClient = FakeBrowserNotificationClient()
        val application = koinApplication {
            modules(browserPlatformModule, remoteApplicationModule, module {
                single<RemoteClient> { client }
                single<RemoteServerStore> { serverStore }
                single<BrowserNotificationClient> { notificationClient }
            })
        }
        val scope = application.koin.createScope<MainScreenScope>()
        val store = ViewModelStore()
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = scope.get<Repository>()
            assertIs<WebRepository>(repository)
            assertSame(application.koin.get<Repository>(), repository)
            val remote = scope.get<RemoteState>()
            assertSame(remote, scope.get<RemoteState>())
            assertSame(scope.get<DashboardNoticeTracker>(), scope.get<DashboardNoticeTracker>())
            assertSame(scope.get<RemoteNotificationWatcher>(), scope.get<RemoteNotificationWatcher>())
            val editor = scope.get<RemoteServerEditor> { parametersOf(null as Long?) }
            store.put("editor", editor)
            assertEquals(RemoteServerTestState.Idle, editor.state.test)
            editor.nameState.setTextAndPlaceCursorAtEnd("Remote server")
            editor.urlState.setTextAndPlaceCursorAtEnd("https://example.com")
            editor.secretState.setTextAndPlaceCursorAtEnd("test-secret")
            val saved = CompletableDeferred<Unit>()
            editor.save { saved.complete(Unit) }
            saved.await()
            val server = serverStore.observe().first().single()
            assertEquals("Remote server", server.name)
            assertEquals("https://example.com", server.url)
            assertEquals("test-secret", server.secret)

            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            assertEquals(listOf(server.url to server.secret), client.connectionTests)
            assertIs<RemoteServerTestState.Success>(editor.state.test)

            editor.secretState.setTextAndPlaceCursorAtEnd("changed-secret")
            Snapshot.sendApplyNotifications()
            advanceUntilIdle()
            assertEquals(
                listOf(server.url to server.secret, server.url to "changed-secret"),
                client.connectionTests,
            )
            assertSame(client, remote.client)
            assertTrue(scope.get<RemoteSshSessions>().sessions.isEmpty())
            val backupViewModel = scope.get<BackupViewModel>()
            store.put("backup", backupViewModel)
            assertTrue(backupViewModel.uiState.value.hasSelection)

            val existingEditor = scope.get<RemoteServerEditor> { parametersOf(server.id) }
            store.put("existingEditor", existingEditor)
            existingEditor.secretState.setTextAndPlaceCursorAtEnd("changed-secret")
            serverStore.writeFailure = IllegalStateException("Storage unavailable")
            var savedAfterFailure = false
            existingEditor.save { savedAfterFailure = true }
            advanceUntilIdle()
            assertFalse(savedAfterFailure)
            assertEquals("Storage unavailable", remote.error)
            assertEquals("changed-secret", existingEditor.secretState.text.toString())
            assertEquals("test-secret", serverStore.observe().first().single().secret)

            serverStore.writeFailure = null
            val retried = CompletableDeferred<Unit>()
            existingEditor.save { retried.complete(Unit) }
            retried.await()
            assertEquals("changed-secret", serverStore.observe().first().single().secret)
        } finally {
            store.clear()
            scope.close()
            application.close()
            Dispatchers.resetMain()
        }
        assertEquals(1, client.closeCount)
    }

    private class FakeClient : FakeRemoteClient() {
        var closeCount = 0
        val connectionTests = mutableListOf<Pair<String, String>>()
        override suspend fun connect(url: String, secret: String) = Version()
        override suspend fun call(method: String, request: ByteArray) = byteArrayOf()
        override fun stream(method: String, request: ByteArray): Flow<ByteArray> = emptyFlow()
        override fun close() { closeCount++ }
        override suspend fun testConnection(url: String, secret: String): String {
            connectionTests.add(url to secret)
            return "test"
        }
        override fun normalizeUrl(value: String) = value
    }
}
