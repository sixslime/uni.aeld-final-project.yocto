#!/bin/bash

source layers/openembedded-core/oe-init-build-env
runqemu qemuarm64 nographic slirp snapshot
