#import "BackgroundUpload.h"

#if __has_include("BackgroundUpload/BackgroundUpload-Swift.h")
#import "BackgroundUpload/BackgroundUpload-Swift.h"
#else
#import "BackgroundUpload-Swift.h"
#endif

@class BackgroundUploadSwift;
@implementation BackgroundUpload {
    // 1. Declare the Swift instance as a private variable
    BackgroundUploadSwift *swiftModule;
}

// initialize
- (instancetype)init {
    if (self = [super init]) {
        swiftModule = [BackgroundUploadSwift new];
        
        // Weak ref to avoid retain cycle if swiftModule retains callback
        // __weak typeof(self) weakSelf = self;
        // [swiftModule setEventCallback:^(NSString *name, NSDictionary *body) {
        //   [weakSelf sendEventWithName:name body:body];
        // }];
    }
    return self;
}

- (NSArray<NSString *> *)supportedEvents {
  return @[@"progress", @"error", @"completed", @"cancelled"];
}

- (void)getFileInfo:(nonnull NSString *)path resolve:(nonnull RCTPromiseResolveBlock)resolve reject:(nonnull RCTPromiseRejectBlock)reject {
  printf("file info called");
  [swiftModule getFileInfo:path resolve:resolve reject:reject];
}

- (void)startUpload:(JS::NativeBackgroundUpload::StartUploadArgs &)options resolve:(nonnull RCTPromiseResolveBlock)resolve reject:(nonnull RCTPromiseRejectBlock)reject {
  NSLog(@"Upload started");
  NSDictionary *optionsDict = @{
      @"url": options.url() ?: @"",
      @"path": options.path() ?: @"",
      @"method": options.method() ?: @"POST",
      @"type": options.type() ?: @"raw",
      @"customUploadId": options.customUploadId() ?: @"",
      @"fieldName": options.field() ?: @"",
      @"headers": options.headers() ?: @{},
      @"parameters": options.parameters() ?: @{},
  };
  NSLog(@"Received options: %@", optionsDict);

  [swiftModule startUpload:optionsDict resolve:resolve reject:reject];
}
- (void)cancelUpload:(nonnull NSString *)uploadId resolve:(nonnull RCTPromiseResolveBlock)resolve reject:(nonnull RCTPromiseRejectBlock)reject {
    [swiftModule cancelUpload:uploadId resolve:resolve reject:reject];
}

- (std::shared_ptr<facebook::react::TurboModule>)getTurboModule:
    (const facebook::react::ObjCTurboModule::InitParams &)params
{
    return std::make_shared<facebook::react::NativeBackgroundUploadSpecJSI>(params);
}

+ (NSString *)moduleName
{
  return @"BackgroundUpload";
}

@end
