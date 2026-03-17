package kdg.be.teamxiv.fourteenstreams.utils.iosHelpers

@Target(
    AnnotationTarget.CLASS,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY,
    AnnotationTarget.CONSTRUCTOR
)
@Retention(AnnotationRetention.SOURCE)
annotation class SwiftImplementation(val notes: String = "")
