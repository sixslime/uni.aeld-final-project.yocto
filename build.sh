#!/bin/bash

TEMPLATECONF=$PWD/layers/meta-remapper/conf/templates/default

source layers/openembedded-core/oe-init-build-env build

bitbake remapper-image
