// Read-only standalone diagnostic. NOT built, installed or run on device.
// Signature source: https://github.com/theos/headers/blob/master/MediaRemote/MediaRemote.h
#import <Foundation/Foundation.h>
#import <dispatch/dispatch.h>
#import <dlfcn.h>
#import <unistd.h>
#import <stdlib.h>
#import <stdio.h>
#include <stdatomic.h>
#include <stdint.h>

typedef void (*GetPID)(dispatch_queue_t, void (^)(int));
typedef void (*GetPlaying)(dispatch_queue_t, void (^)(Boolean));
static atomic_uint completed;
static atomic_int ownerPID;
static atomic_bool playing;
static atomic_bool finishing;
static void finish(const char *status, int code) {
    if (atomic_exchange(&finishing, true)) return;
    unsigned bits = atomic_load(&completed);
    printf("{\"status\":\"%s\",\"pidAvailable\":%s,\"ownerPID\":%d,\"playingAvailable\":%s,\"isPlaying\":%s}\n",
        status, (bits & 1) ? "true" : "false", atomic_load(&ownerPID),
        (bits & 2) ? "true" : "false", atomic_load(&playing) ? "true" : "false");
    fflush(stdout);
    // No dlclose, block release, or callback-code teardown while process lives.
    // Process exit terminates all its threads/address space together.
    _Exit(code);
}
static void mark(unsigned bit) {
    unsigned bits = atomic_fetch_or(&completed, bit) | bit;
    if (bits == 3) finish("complete", 0);
}
int main(void) {
 @autoreleasepool {
    atomic_init(&completed, 0); atomic_init(&ownerPID, -1);
    atomic_init(&playing, false); atomic_init(&finishing, false);
    void *handle = dlopen("/System/Library/PrivateFrameworks/MediaRemote.framework/MediaRemote", RTLD_LAZY | RTLD_LOCAL);
    if (!handle) finish("framework_unavailable", 2);
    GetPID getPID = (GetPID)dlsym(handle, "MRMediaRemoteGetNowPlayingApplicationPID");
    GetPlaying getPlaying = (GetPlaying)dlsym(handle, "MRMediaRemoteGetNowPlayingApplicationIsPlaying");
    if (!getPID || !getPlaying) finish("export_unavailable", 3);
    // No captured automatic variables: Clang emits global blocks, valid until exit.
    void (^pidCompletion)(int) = ^(int pid) {
        atomic_store(&ownerPID, pid); mark(1);
    };
    void (^playingCompletion)(Boolean) = ^(Boolean value) {
        atomic_store(&playing, value != 0); mark(2);
    };
    dispatch_queue_t queue = dispatch_get_main_queue();
    // Real wall-clock deadline, active even if the dispatch main queue is blocked.
    dispatch_after(dispatch_time(DISPATCH_TIME_NOW, 5 * NSEC_PER_SEC),
        dispatch_get_global_queue(DISPATCH_QUEUE_PRIORITY_DEFAULT, 0), ^{ finish("timeout", 4); });
    getPID(queue, pidCompletion);
    getPlaying(queue, playingCompletion);
    dispatch_main();
 }
}
