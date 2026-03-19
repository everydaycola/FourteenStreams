package kdg.be.teamxiv.fourteenstreams.utils.iosHelpers

/**
 * An annotation to mark that a specific class, function, property ... is not implemented in
 * the kotlin iosMain structure but rather implemented in the root/iosApp/iosApp swift codebase.
 *
 * This helps to visuaize when code was written in swift so you don't end up searching for classes
 * that don't exist in the kotlin environment.
 *
 * @property notes Optional extra information necessary to understand the implementation.
 */
@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.CONSTRUCTOR
)
@Retention(AnnotationRetention.SOURCE)
annotation class SwiftImplementation(val notes: String = "")
