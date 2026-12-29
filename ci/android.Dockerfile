# 构建环境：JDK 17 + Android SDK（platform 36 / build-tools 36.0.0）
# 供 .cnb.yml 的 build-and-test 流水线通过 docker.build 构建，CNB 会缓存构建后的镜像。
FROM eclipse-temurin:17-jdk-jammy

ENV ANDROID_HOME=/opt/android-sdk \
    ANDROID_SDK_ROOT=/opt/android-sdk

RUN apt-get update \
    && apt-get install -y --no-install-recommends ca-certificates git unzip wget \
    && rm -rf /var/lib/apt/lists/*

RUN mkdir -p "$ANDROID_HOME/cmdline-tools" \
    && wget -q -O /tmp/cmdline-tools.zip \
       https://mirrors.cloud.tencent.com/AndroidSDK/commandlinetools-linux-11076708_latest.zip \
    && unzip -q /tmp/cmdline-tools.zip -d "$ANDROID_HOME/cmdline-tools" \
    && mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest" \
    && rm /tmp/cmdline-tools.zip \
    && yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" \
       --sdk_root="$ANDROID_HOME" --licenses > /dev/null \
    && "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" \
       --sdk_root="$ANDROID_HOME" \
       "platforms;android-36" "build-tools;36.0.0" "platform-tools"

ENV PATH="$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools"
