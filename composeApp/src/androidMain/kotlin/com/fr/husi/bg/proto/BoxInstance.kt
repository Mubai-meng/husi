package com.fr.husi.bg.proto

import com.fr.husi.bg.AbstractInstance
import com.fr.husi.bg.PluginConfig
import com.fr.husi.bg.buildPluginSpecs
import com.fr.husi.bg.initPlugins
import com.fr.husi.database.ProxyEntity
import com.fr.husi.fmt.ConfigBuildResult
import com.fr.husi.fmt.ConfigMetadata
import com.fr.husi.fmt.buildConfig
import com.fr.husi.ktx.Logs
import com.fr.husi.ktx.deleteBlocking
import com.fr.husi.proto.v1.ClientMetadata
import com.fr.husi.proto.v1.StartServiceRequest
import com.fr.husi.repository.resolveAndroidRepository
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.resolve

abstract class BoxInstance(
    val profile: ProxyEntity,
) : AbstractInstance {

    lateinit var metadata: ConfigMetadata

    private var pendingConfigJson: String? = null

    val pluginConfigs = hashMapOf<Int, PluginConfig>()
    private val externalInstances = hashMapOf<Int, AbstractInstance>()
    private var cacheFiles = ArrayList<PlatformFile>()

    /**
     * Config has been built. The box instance itself is only created at
     * [launch] via [startService], so call sites that only need the config
     * must not wait for [hasInstance].
     */
    fun isInitialized(): Boolean {
        return ::metadata.isInitialized
    }

    protected open suspend fun buildConfig(): ConfigBuildResult {
        return buildConfig(profile)
    }

    open suspend fun init() {
        val result = buildConfig()
        metadata = result.metadata
        pendingConfigJson = result.configJson
        // Fail fast on missing plugins before the foreground service escalates.
        pluginConfigs.putAll(initPlugins(metadata, cacheFiles))
    }

    override suspend fun launch() {
        for ((chain) in metadata.externalIndex) {
            chain.entries.forEach { [port, _] ->
                if (externalInstances.containsKey(port)) {
                    externalInstances[port]!!.launch()
                }
            }
        }
        val specs = buildPluginSpecs(metadata, pluginConfigs)
        val configJson = checkNotNull(pendingConfigJson) { "instance already launched" }
        pendingConfigJson = null
        val request = StartServiceRequest(
            config = configJson,
            plugins = specs,
            client_metadata = ClientMetadata(
                profile_id = profile.id,
                profile_name = profile.displayNameForService(),
            ),
        )
        // Match the Kotlin pool's working dir: keep plugin files out of backup.
        val pluginDir = resolveAndroidRepository().noBackupFilesDir.resolve("plugin")
        pluginDir.createDirectories()
        resolveAndroidRepository().boxService!!.startService(
            request.encode(),
            pluginDir.absolutePath(),
        )
    }

    override fun close() {
        for (instance in externalInstances.values) {
            val _ = runCatching {
                instance.close()
            }
        }

        cacheFiles.removeAll {
            val _ = it.deleteBlocking()
            true
        }

        // Unconditional: stopService also tears down the Go plugin pool, and the
        // plugin processes must not outlive an instance that already went away.
        // A core that cannot close ends this process itself, so there is nothing
        // to recover from here.
        runCatching {
            resolveAndroidRepository().boxService?.stopService()
        }.onFailure {
            Logs.w(it)
        }
    }

}
