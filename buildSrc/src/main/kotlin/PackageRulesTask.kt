import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import javax.inject.Inject

/**
 * Copies the rule packs from the top-level rules/ folder into the app's assets as assets/rules/.
 *
 * Only *.json is copied, so rules/README.md and anything else kept beside the packs never ships.
 * Rules are data (hard rule 4): a new bank is a new JSON file here, never a code change.
 */
abstract class PackageRulesTask : DefaultTask() {
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val rulesDir: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @get:Inject
    abstract val fileSystem: FileSystemOperations

    @TaskAction
    fun packageRules() {
        fileSystem.sync {
            from(rulesDir) { include("*.json") }
            into(outputDir.dir("rules"))
        }
    }
}
