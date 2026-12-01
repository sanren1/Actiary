# Third-party notices

## Backdrop

- Version: 2.0.1
- License: Apache-2.0 (full text below and in `third_party/backdrop/LICENSE`)
- Copyright 2025 Kyant
- Vendored at: `app/src/main/java/com/kyant/backdrop/`
- Files were modified for Kotlin 2.1 / Compose 1.8 (Android only; expect/actual merged, context parameter and `com.kyant.shapes` dependency removed). Each modified file carries a `// Modified for Actiary:` line.
- Also includes adapted (rewritten) code from the catalog examples of the same repository (Apache-2.0): `glass/PressDragState.kt`, `glass/InspectDragGestures.kt` and the interactive controls built on them.
- Project: <https://github.com/Kyant0/AndroidLiquidGlass>
- Source: <https://github.com/Kyant0/AndroidLiquidGlass/blob/kmp/LICENSE>

```
   Copyright 2025 Kyant

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
```

## Glasmio

- Spring and deformation parameters (damping ratio / response, minimum lift time, flex limits) reference the documentation of NEORUAA/Glasmio (Apache-2.0); numbers only, no code copied.
- Project: <https://github.com/NEORUAA/Glasmio>
- Source: <https://github.com/NEORUAA/Glasmio/blob/main/LICENSE>

## Persona-IM

- Architecture and skewed polygon / hard-shadow motion patterns reference `chris-horner/Persona-IM` (Apache-2.0); design pattern reference only, no source code copied.
- License: Apache-2.0 (full text below)
- Project: <https://github.com/chris-horner/Persona-IM>
- Source: <https://github.com/chris-horner/Persona-IM/blob/main/LICENSE>

## Google ML Kit Text Recognition v2

- Version: `com.google.mlkit:text-recognition-chinese:16.0.1`
- Uses the bundled Chinese model.
- Provider: Google LLC
- Terms: ML Kit Terms of Service, incorporating the Google APIs Terms of Service.
- ML Kit Terms of Service: <https://developers.google.com/ml-kit/terms>
- Google APIs Terms of Service: <https://developers.google.com/terms>
- Project: <https://developers.google.com/ml-kit/vision/text-recognition/v2>

## Calendar (kizitonwose)

- Version: `com.kizitonwose.calendar:compose:2.6.2`
- License: MIT (full text below)
- Copyright (c) 2019 Kizito Nwose
- Project: <https://github.com/kizitonwose/Calendar>
- Source: <https://github.com/kizitonwose/Calendar/blob/2.6.2/LICENSE.md>

## Coil

- Version: `io.coil-kt.coil3:coil-compose:3.2.0`
- License: Apache-2.0 (full text below)
- Copyright 2025 Coil Contributors
- Project: <https://github.com/coil-kt/coil>
- Source: <https://github.com/coil-kt/coil/blob/3.2.0/LICENSE.txt>

## AndroidX

- Versions: Room 2.7.1, DataStore 1.1.7, Compose BOM 2025.06.00, Material Icons Extended 1.7.8, Activity Compose 1.10.1, Lifecycle 2.8.7, and Core 1.15.0
- License: Apache-2.0 (full text below)
- Copyright The Android Open Source Project
- Project: <https://developer.android.com/jetpack/androidx>
- Source: <https://android.googlesource.com/platform/frameworks/support/+/androidx-main/LICENSE.txt>

## Kotlin

- Version: `org.jetbrains.kotlin:kotlin-stdlib:2.1.21`
- License: Apache-2.0 (full text below)
- Project: <https://kotlinlang.org>
- Source: <https://github.com/JetBrains/kotlin/blob/v2.1.21/license/LICENSE.txt>

## kotlinx.coroutines

- Version: `org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2`
- License: Apache-2.0 (full text below)
- Project: <https://github.com/Kotlin/kotlinx.coroutines>
- Source: <https://github.com/Kotlin/kotlinx.coroutines/blob/1.10.2/LICENSE.txt>

## org.json

- Version: `org.json:json:20240303`
- Scope: JVM unit tests only. This artifact is not included in the Android app.
- License: Public Domain (full text below)
- Project: <https://github.com/stleary/JSON-java>
- Source: <https://github.com/stleary/JSON-java/blob/20240303/LICENSE>

## free-exercise-db

- Author: `yuhonas`
- Purpose: Built-in strength exercise & muscle-group taxonomy reference (taxonomy and naming reference only; no upstream files copied).
- License: Unlicense (Public Domain; full text below)
- Project: <https://github.com/yuhonas/free-exercise-db>
- Source: <https://github.com/yuhonas/free-exercise-db/blob/main/LICENSE>

## react-native-body-highlighter

- Author: `HichamELBSI`
- Purpose: Muscle map outlines (male body and muscle path data, adapted: split into sub-regions, head replaced).
- License: MIT (full text below)
- Copyright (c) 2022 ELABBASSI Hicham
- Project: <https://github.com/HichamELBSI/react-native-body-highlighter>
- Source: <https://github.com/HichamELBSI/react-native-body-highlighter/blob/main/LICENSE>

## Open Food Facts

- Purpose: Online food calorie lookup when there is no local match (search only; results shown are not stored unless the user logs them).
- License: Open Database License (ODbL) 1.0 (summary below)
- Project: <https://world.openfoodfacts.org>
- Source: <https://opendatacommons.org/licenses/odbl/1-0/>

## USDA FoodData Central

- Purpose: Reference values for the built-in food library (nutrition facts only; no files copied).
- License: CC0 1.0 (Public Domain Dedication; summary below)
- Project: <https://fdc.nal.usda.gov>
- Source: <https://fdc.nal.usda.gov/about.html>

## China Food Composition Tables (6th edition)

- Purpose: Reference values for the built-in food library (factual nutrition data; no text or tables copied).
- License: Factual data, no license text applies
- Project: <https://www.chinanutri.cn>

## Apache License 2.0

```
                                 Apache License
                           Version 2.0, January 2004
                        http://www.apache.org/licenses/

   TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

   1. Definitions.

      "License" shall mean the terms and conditions for use, reproduction,
      and distribution as defined by Sections 1 through 9 of this document.

      "Licensor" shall mean the copyright owner or entity authorized by
      the copyright owner that is granting the License.

      "Legal Entity" shall mean the union of the acting entity and all
      other entities that control, are controlled by, or are under common
      control with that entity. For the purposes of this definition,
      "control" means (i) the power, direct or indirect, to cause the
      direction or management of such entity, whether by contract or
      otherwise, or (ii) ownership of fifty percent (50%) or more of the
      outstanding shares, or (iii) beneficial ownership of such entity.

      "You" (or "Your") shall mean an individual or Legal Entity
      exercising permissions granted by this License.

      "Source" form shall mean the preferred form for making modifications,
      including but not limited to software source code, documentation
      source, and configuration files.

      "Object" form shall mean any form resulting from mechanical
      transformation or translation of a Source form, including but
      not limited to compiled object code, generated documentation,
      and conversions to other media types.

      "Work" shall mean the work of authorship, whether in Source or
      Object form, made available under the License, as indicated by a
      copyright notice that is included in or attached to the work
      (an example is provided in the Appendix below).

      "Derivative Works" shall mean any work, whether in Source or Object
      form, that is based on (or derived from) the Work and for which the
      editorial revisions, annotations, elaborations, or other modifications
      represent, as a whole, an original work of authorship. For the purposes
      of this License, Derivative Works shall not include works that remain
      separable from, or merely link (or bind by name) to the interfaces of,
      the Work and Derivative Works thereof.

      "Contribution" shall mean any work of authorship, including
      the original version of the Work and any modifications or additions
      to that Work or Derivative Works thereof, that is intentionally
      submitted to Licensor for inclusion in the Work by the copyright owner
      or by an individual or Legal Entity authorized to submit on behalf of
      the copyright owner. For the purposes of this definition, "submitted"
      means any form of electronic, verbal, or written communication sent
      to the Licensor or its representatives, including but not limited to
      communication on electronic mailing lists, source code control systems,
      and issue tracking systems that are managed by, or on behalf of, the
      Licensor for the purpose of discussing and improving the Work, but
      excluding communication that is conspicuously marked or otherwise
      designated in writing by the copyright owner as "Not a Contribution."

      "Contributor" shall mean Licensor and any individual or Legal Entity
      on behalf of whom a Contribution has been received by Licensor and
      subsequently incorporated within the Work.

   2. Grant of Copyright License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      copyright license to reproduce, prepare Derivative Works of,
      publicly display, publicly perform, sublicense, and distribute the
      Work and such Derivative Works in Source or Object form.

   3. Grant of Patent License. Subject to the terms and conditions of
      this License, each Contributor hereby grants to You a perpetual,
      worldwide, non-exclusive, no-charge, royalty-free, irrevocable
      (except as stated in this section) patent license to make, have made,
      use, offer to sell, sell, import, and otherwise transfer the Work,
      where such license applies only to those patent claims licensable
      by such Contributor that are necessarily infringed by their
      Contribution(s) alone or by combination of their Contribution(s)
      with the Work to which such Contribution(s) was submitted. If You
      institute patent litigation against any entity (including a
      cross-claim or counterclaim in a lawsuit) alleging that the Work
      or a Contribution incorporated within the Work constitutes direct
      or contributory patent infringement, then any patent licenses
      granted to You under this License for that Work shall terminate
      as of the date such litigation is filed.

   4. Redistribution. You may reproduce and distribute copies of the
      Work or Derivative Works thereof in any medium, with or without
      modifications, and in Source or Object form, provided that You
      meet the following conditions:

      (a) You must give any other recipients of the Work or
          Derivative Works a copy of this License; and

      (b) You must cause any modified files to carry prominent notices
          stating that You changed the files; and

      (c) You must retain, in the Source form of any Derivative Works
          that You distribute, all copyright, patent, trademark, and
          attribution notices from the Source form of the Work,
          excluding those notices that do not pertain to any part of
          the Derivative Works; and

      (d) If the Work includes a "NOTICE" text file as part of its
          distribution, then any Derivative Works that You distribute must
          include a readable copy of the attribution notices contained
          within such NOTICE file, excluding those notices that do not
          pertain to any part of the Derivative Works, in at least one
          of the following places: within a NOTICE text file distributed
          as part of the Derivative Works; within the Source form or
          documentation, if provided along with the Derivative Works; or,
          within a display generated by the Derivative Works, if and
          wherever such third-party notices normally appear. The contents
          of the NOTICE file are for informational purposes only and
          do not modify the License. You may add Your own attribution
          notices within Derivative Works that You distribute, alongside
          or as an addendum to the NOTICE text from the Work, provided
          that such additional attribution notices cannot be construed
          as modifying the License.

      You may add Your own copyright statement to Your modifications and
      may provide additional or different license terms and conditions
      for use, reproduction, or distribution of Your modifications, or
      for any such Derivative Works as a whole, provided Your use,
      reproduction, and distribution of the Work otherwise complies with
      the conditions stated in this License.

   5. Submission of Contributions. Unless You explicitly state otherwise,
      any Contribution intentionally submitted for inclusion in the Work
      by You to the Licensor shall be under the terms and conditions of
      this License, without any additional terms or conditions.
      Notwithstanding the above, nothing herein shall supersede or modify
      the terms of any separate license agreement you may have executed
      with Licensor regarding such Contributions.

   6. Trademarks. This License does not grant permission to use the trade
      names, trademarks, service marks, or product names of the Licensor,
      except as required for reasonable and customary use in describing the
      origin of the Work and reproducing the content of the NOTICE file.

   7. Disclaimer of Warranty. Unless required by applicable law or
      agreed to in writing, Licensor provides the Work (and each
      Contributor provides its Contributions) on an "AS IS" BASIS,
      WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or
      implied, including, without limitation, any warranties or conditions
      of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A
      PARTICULAR PURPOSE. You are solely responsible for determining the
      appropriateness of using or redistributing the Work and assume any
      risks associated with Your exercise of permissions under this License.

   8. Limitation of Liability. In no event and under no legal theory,
      whether in tort (including negligence), contract, or otherwise,
      unless required by applicable law (such as deliberate and grossly
      negligent acts) or agreed to in writing, shall any Contributor be
      liable to You for damages, including any direct, indirect, special,
      incidental, or consequential damages of any character arising as a
      result of this License or out of the use or inability to use the
      Work (including but not limited to damages for loss of goodwill,
      work stoppage, computer failure or malfunction, or any and all
      other commercial damages or losses), even if such Contributor
      has been advised of the possibility of such damages.

   9. Accepting Warranty or Additional Liability. While redistributing
      the Work or Derivative Works thereof, You may choose to offer,
      and charge a fee for, acceptance of support, warranty, indemnity,
      or other liability obligations and/or rights consistent with this
      License. However, in accepting such obligations, You may act only
      on Your own behalf and on Your sole responsibility, not on behalf
      of any other Contributor, and only if You agree to indemnify,
      defend, and hold each Contributor harmless for any liability
      incurred by, or claims asserted against, such Contributor by reason
      of your accepting any such warranty or additional liability.

   END OF TERMS AND CONDITIONS

   APPENDIX: How to apply the Apache License to your work.

      To apply the Apache License to your work, attach the following
      boilerplate notice, with the fields enclosed by brackets "[]"
      replaced with your own identifying information. (Don't include
      the brackets!)  The text should be enclosed in the appropriate
      comment syntax for the file format. We also recommend that a
      file or class name and description of purpose be included on the
      same "printed page" as the copyright notice for easier
      identification within third-party archives.

   Copyright [yyyy] [name of copyright owner]

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
```

## MIT License (Calendar)

```
The MIT License (MIT)

Copyright (c) 2019 Kizito Nwose

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## JSON-java 20240303 License

```
Public Domain.
```

## Unlicense (free-exercise-db)

```
Unlicense (Public Domain).
```

## MIT License (react-native-body-highlighter)

```
MIT License

Copyright (c) 2022 ELABBASSI Hicham

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

## ODbL 1.0 (Open Food Facts)

```
Open Food Facts data is available under the Open Database License (ODbL) 1.0.
Individual contents are under the Database Contents License 1.0.
Full text: https://opendatacommons.org/licenses/odbl/1-0/
```

## CC0 1.0 (USDA FoodData Central)

```
USDA FoodData Central data is dedicated to the public domain under CC0 1.0 Universal.
Full text: https://creativecommons.org/publicdomain/zero/1.0/
```

## Factual data (China Food Composition Tables)

```
Nutrition values are facts and are not subject to copyright. No upstream text or tables are reproduced.
```
