ROOT_PATH := $(call my-dir)

# ==========================================================
# 1. hev-socks5-tunnel (lwIP-based TUN -> SOCKS5 engine)
# ==========================================================
HEV_DIR := $(ROOT_PATH)/hev-socks5-tunnel

ifeq ($(filter $(modules-get-list),yaml),)
    include $(HEV_DIR)/third-part/yaml/Android.mk
endif
ifeq ($(filter $(modules-get-list),lwip),)
    include $(HEV_DIR)/third-part/lwip/Android.mk
endif
ifeq ($(filter $(modules-get-list),hev-task-system),)
    ENABLE_MEMALLOC_SLICE := 0
    include $(HEV_DIR)/third-part/hev-task-system/Android.mk
endif

LOCAL_PATH := $(HEV_DIR)
SRCDIR := $(LOCAL_PATH)/src
include $(LOCAL_PATH)/build.mk

HEV_SOCKS5_TUNNEL_SRC := $(patsubst $(SRCDIR)/%,src/%,$(SRCFILES))
HEV_SOCKS5_TUNNEL_INCLUDES := \
    $(LOCAL_PATH)/src \
    $(LOCAL_PATH)/src/misc \
    $(LOCAL_PATH)/src/core/include \
    $(LOCAL_PATH)/third-part/yaml/include \
    $(LOCAL_PATH)/third-part/lwip/src/include \
    $(LOCAL_PATH)/third-part/lwip/src/ports/include \
    $(LOCAL_PATH)/third-part/hev-task-system/include

include $(CLEAR_VARS)
LOCAL_MODULE := hev-socks5-tunnel
LOCAL_SRC_FILES := $(HEV_SOCKS5_TUNNEL_SRC)
LOCAL_C_INCLUDES := $(HEV_SOCKS5_TUNNEL_INCLUDES)
LOCAL_CFLAGS += -DFD_SET_DEFINED -DSOCKLEN_T_DEFINED -DENABLE_LIBRARY
LOCAL_CFLAGS += -DPKGNAME=com/opendpi/app/vpn -DCLSNAME=TunnelNative
LOCAL_CFLAGS += -fno-stack-clash-protection $(VERSION_CFLAGS)
ifeq ($(TARGET_ARCH_ABI),armeabi-v7a)
LOCAL_CFLAGS += -mfpu=neon
endif
LOCAL_STATIC_LIBRARIES := yaml lwip hev-task-system
LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
include $(BUILD_SHARED_LIBRARY)

# ==========================================================
# 2. byedpi (ciadpi DPI bypass engine + JNI bridge)
# ==========================================================
LOCAL_PATH := $(ROOT_PATH)

include $(CLEAR_VARS)
LOCAL_MODULE := byedpi
LOCAL_SRC_FILES := \
    byedpi_jni.c \
    byedpi/packets.c \
    byedpi/main.c \
    byedpi/conev.c \
    byedpi/proxy.c \
    byedpi/desync.c \
    byedpi/mpool.c \
    byedpi/extend.c
LOCAL_C_INCLUDES := $(LOCAL_PATH)/byedpi
LOCAL_CFLAGS += -D_DEFAULT_SOURCE -DANDROID_APP -Dmain=byedpi_cli_main -std=c11 -O3
LOCAL_CFLAGS += -Wall -Wno-unused -Wno-unused-parameter -Wno-sign-compare
LOCAL_LDLIBS := -llog
LOCAL_LDFLAGS += -Wl,-z,max-page-size=16384 -Wl,-z,common-page-size=16384
include $(BUILD_SHARED_LIBRARY)
