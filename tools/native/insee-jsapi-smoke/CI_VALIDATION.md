# Native feasibility CI validation trigger

This file is on a temporary validation branch so the repository's pull-request workflow can exercise the corrected Mozilla bootstrap invocation. It is not part of the product and must not be merged. Close the validation pull request after its workflow result is recorded.

The retry also validates the corrected Mozilla bootstrap toolchain root at `$HOME/.mozbuild/mozboot`.

Retry trigger after isolating Mozilla's actual MOZBUILD_PATH and removing any partial cached NDK extraction before unpacking.
