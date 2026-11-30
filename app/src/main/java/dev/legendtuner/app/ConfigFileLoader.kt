package dev.legendtuner.app

import dev.legendtuner.app.access.FileAccess
import dev.legendtuner.app.data.ConfigDocument
import dev.legendtuner.app.data.DocumentSize
import dev.legendtuner.app.data.FeralTitle

data class ConfigLoadFailure(
    val message: String,
    val notFound: Boolean = false
)

sealed interface ConfigLoadResult {
    data class Success(val config: LoadedConfig) : ConfigLoadResult
    data class Failure(val failure: ConfigLoadFailure) : ConfigLoadResult
}

/**
 * Reads and validates one Feral registry file. Keeping this boundary separate from the
 * ViewModel makes the read path independently testable and keeps UI state out of file I/O.
 */
class ConfigFileLoader {
    suspend fun load(access: FileAccess, title: FeralTitle?): ConfigLoadResult {
        val label = title?.label ?: "Manual file"
        val file = try {
            access.locate()
        } catch (e: Exception) {
            return ConfigLoadResult.Failure(
                ConfigLoadFailure("Could not inspect the $label preferences file: ${e.message ?: "read failed"}")
            )
        }
        if (file == null) {
            return ConfigLoadResult.Failure(
                ConfigLoadFailure(
                    "The $label preferences file was not found. Launch the game once, or use manual mode.",
                    notFound = true
                )
            )
        }

        // Refuse on the size the filesystem reports, before allocating anything: the bounded
        // read below is the memory guard, but it can only report how much it read before
        // giving up ("10.1 MB") rather than the file's real size (TICKET-0019).
        if (file.size > DocumentSize.MAX_BYTES) {
            return ConfigLoadResult.Failure(
                ConfigLoadFailure(
                    "This file is ${DocumentSize.describe(file.size)}; Config Tuner opens config files up to " +
                        "${DocumentSize.describe(DocumentSize.MAX_BYTES)}."
                )
            )
        }

        val bytes = try {
            access.read(file.path)
        } catch (e: Exception) {
            return ConfigLoadResult.Failure(
                ConfigLoadFailure("Could not read the $label preferences file: ${e.message ?: "read failed"}")
            )
        }

        val document = try {
            ConfigDocument.parse(bytes)
        } catch (e: Exception) {
            return ConfigLoadResult.Failure(
                ConfigLoadFailure("Could not parse the $label preferences file: ${e.message ?: "invalid XML"}")
            )
        }

        try {
            if (title?.legacyGuided == true) document.validate() else document.validateRegistry()
        } catch (e: Exception) {
            return ConfigLoadResult.Failure(
                ConfigLoadFailure("The $label preferences file is not valid: ${e.message ?: "validation failed"}")
            )
        }

        return ConfigLoadResult.Success(LoadedConfig(document, access, file, bytes))
    }
}
