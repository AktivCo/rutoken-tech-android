[Russian/Русский](README_RUS.md)

# Description

Rutoken Technologies is an application for demonstrating the capabilities of the Rutoken ECP line on mobile devices
based on Android 7 and newer.

The application contains three sections:

* Certification Authority — designed to demonstrate the capabilities of the test certification authority. Here you can
  generate a key pair and issue a test certificate on a mobile device. Created objects can be used in the Bank section.
* Bank — designed to demonstrate the scenarios of work with Rutoken devices in bank apps. Here you can sign a test
  payment document, check the validity of the electronic signature of incoming documents, encrypt and decrypt a bank
  document.
* Mobile teams — designed to demonstrate the scenario of a team with multiple Rutoken devices working on the same mobile
  device. Here you can sign documents with one or multiple electronic signatures, check who has signed the document and
  share the signed document with others.

The project consists of two Gradle modules:

* `module.rutoken-tech` is the main module containing all the business logic and UI of the application;
* `test.use-cases-tests` is a module of instrumentation tests in which the correctness of performing various operations
  with the token is checked.

The project has several build options configured to implement possible integration options with Rutoken devices:

* `standalone` — Rutoken integration using
  the [rtpcscbridge](https://search.maven.org/artifact/ru.rutoken.rtpcscbridge/rtpcscbridge) library. The library
  documentation is located in
  the [android-standalone-scheme-docs](https://github.com/AktivCo/android-standalone-scheme-docs) repository.
* `rtpcsc` — Rutoken integration using the "Rutoken Control Panel" application and the library `rtpcsc.aar`.
  Description of the integration scheme is available on
  the [Integration using the Rutoken Control Panel](https://dev.rutoken.ru/pages/viewpage.action?pageId=54395671) page
  of the Rutoken documentation portal.

# Requirements

Rutoken Technologies application should be built using Android SDK Platform 37 or newer and launched on devices with
Android 7 (API level 24) and newer.

External dependencies required to build the application can be found in
the [Rutoken SDK](https://www.rutoken.ru/developers/sdk/). Required libraries:

* librtpkcs11ecp.so for the architectures: `armv7a` and `arm64`.
* rtpcsc.aar if you want to build the `rtpcsc` variant.

# Preliminary actions

To work in the Bank and Mobile teams sections, you must have a key pair and a certificate on your Rutoken ECP device. If
your device doesn't contain a key pair and a certificate, you can create them in the Certification authority section for
testing purposes. Or follow these steps on your desktop computer:

1. Download and install [Rutoken Plugin](https://www.rutoken.ru/products/all/rutoken-plugin/) on your computer.
2. Restart the browser to finish plugin installation.
3. Open [Rutoken registration center](https://ra.rutoken.ru/) website via browser.
4. Connect your Rutoken ECP device to the computer.
5. Make sure that the website has detected your device.
6. Follow the instructions on the website and create a GOST R 34.10-2012 256 bits key pair and a certificate.
7. Make sure that the website has detected the created key pair and the certificate on your device.
8. Disconnect your Rutoken device from your computer and use it with your Android device.

# How to build

1. Before building the project, copy the downloaded external dependencies to the `external` directory. Files location
   example is shown below:

    ```Text
    external
    | - pkcs11ecp
    |   | - android-armv7a
    |   |   | - lib
    |   |   |   | - librtpkcs11ecp.so
    |   | - android-arm64
    |   |   | - lib
    |   |   |   | - librtpkcs11ecp.so
    | - rtpcsc
    |   | - java
    |   |   | - rtpcsc-<rtpcsc_version>.aar
    ```

2. You can build the project in the following ways:

    * Using Android Studio. The build instructions can be found in the
      article [Build and run your app](https://developer.android.com/studio/run) in Google's Android documentation.

    * Using Gradle from terminal. In this case, you should run the command in the terminal:

   ```shell
   ./gradlew :module.rutoken-tech:assemble
   ```

   After that, the apk files of the application can be found in the
   directory `module.rutoken-tech/build/outputs/apk/<flavor>/<build_type>`, where `<flavor>` is the build flavor
   (`standalone` or `rtpcsc`) and `<build_type>` is the build type (debug or release).

# Restrictions

Rutoken Technologies application can only be run on physical devices, not on emulators.

# Licenses

The project source code is distributed under the [BSD-2-Clause License](LICENSE).
