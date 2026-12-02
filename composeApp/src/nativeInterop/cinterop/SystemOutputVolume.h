#import <Foundation/Foundation.h>
#import <AVFAudio/AVFAudio.h>

// NSObject's KVO callback is a category method, imported by Kotlin as an
// extension (not overridable). A formal protocol exposes the same public
// Objective-C selector as an overridable method without swizzling or private API.
@protocol MAOutputVolumeObserving <NSObject>
- (void)observeValueForKeyPath:(nullable NSString *)keyPath
                    ofObject:(nullable id)object
                      change:(nullable NSDictionary<NSKeyValueChangeKey, id> *)change
                     context:(nullable void *)context;
@end

// outputVolume is also declared in an Objective-C category. Keep the getter
// typed against Apple's header instead of relying on platform extension imports.
static inline float MAReadOutputVolume(AVAudioSession * _Nonnull session) {
    return session.outputVolume;
}

// Use Objective-C dispatch in the regression test, not a direct Kotlin call.
static inline void MADeliverOutputVolumeNotification(
    id<MAOutputVolumeObserving> _Nonnull observer,
    AVAudioSession * _Nonnull session
) {
    [observer observeValueForKeyPath:@"outputVolume"
                           ofObject:session
                             change:nil
                            context:NULL];
}
