.. _what_is_new_3_0:

What is new for uDig 3.0
========================

This is a release candidate, prior to the creation of a stable 3.0.x series. uDig 3.0 provides the same API as uDig 2.3 but runs on an updated runtime: uDig moved from Java 8 to Java 11 and then to Java 17. Please consult :ref:`what_is_new_3_0_upgrade_notes` in case you are using SDK to build your own geospatial application with uDig.

.. contents:: :local:
   :depth: 1

Improvements and Fixes
----------------------
* `#616 <https://github.com/locationtech/udig-platform/issues/616>`_ : fixed NullPointerException in CommandManager if undo or redo is executed in the calling thread
* `#688 <https://github.com/locationtech/udig-platform/pull/688>`_ : fixed empty rows in the feature table after deleting features

Updated Runtime: Java 17
------------------------

**Java 17 is required to build and run uDig**, Java 8 and Java 11 are not supported anymore. The update was done in two steps:

* **Java 11** (`#686 <https://github.com/locationtech/udig-platform/pull/686>`_): uDig has been updated to Eclipse Platform Release 2022-03 and Tycho 2.7.5. Java Advanced Imaging and ImageIO are shipped as bundles with uDig. The tests use Mockito 5.25.0 and ByteBuddy 1.18.17 (`#701 <https://github.com/locationtech/udig-platform/pull/701>`_).
* **Java 17**: uDig is compiled for and requires Java 17. The test dependency JNA has been updated to 5.12.1 (from Eclipse Orbit 2023-03), a version supporting Java 17.

Updated 3rd-party Dependencies
------------------------------

* Eclipse Platform Release 2022-03 (previously 2019-03)
* Tycho 2.7.5 (previously 1.6.0)
* Mockito 5.25.0, ByteBuddy 1.18.17 and JNA 5.12.1 for tests

.. _what_is_new_3_0_upgrade_notes:

Upgrade notes for SDK users
---------------------------

The uDig API is the same as in uDig 2.3, so applications and plug-ins based on the uDig SDK usually need changes to their build and runtime environment only:

* **Java 17** is required. Set ``Bundle-RequiredExecutionEnvironment: JavaSE-17`` in your bundles, use the ``JavaSE-17`` JRE container in your Eclipse ``.classpath`` files and set the compiler compliance level of your IDE to 17.
* **Target platform** has to be based on Eclipse Release 2022-03, see the uDig target definition ``extras/org.locationtech.udig.target``.
* **Bundle dependencies** to uDig bundles with a lower bound of ``bundle-version="2.3.0"`` are still valid.
* **Java Advanced Imaging and ImageIO** are shipped as bundles with uDig, a Java installation with JAI and ImageIO installed into the JRE is not required anymore.
* **Internal Eclipse APIs** might have been changed or removed with Eclipse 2022-03. For example ``org.eclipse.ui.internal.dialogs.DialogUtil.removeAccel(String)`` does not exist anymore, use ``org.eclipse.jface.action.LegacyActionTools.removeMnemonics(String)`` instead.
* ``org.eclipse.core.runtime.Status`` created without message now uses the message of the given exception instead of an empty string.
* **Tests using Mockito** need Mockito 4 or newer (uDig uses Mockito 5.25.0): the bundle is called ``org.mockito.mockito-core`` instead of ``org.mockito``. Mockito 2 and ByteBuddy 1.9 cannot create mocks on Java 17.

If you build your application with Tycho, please consider the following changes when updating from Tycho 1.x to Tycho 2.7.5:

* Maven 3.6.3 or newer is required.
* Packaging type ``eclipse-update-site`` is not supported anymore, use ``eclipse-repository`` and rename ``site.xml`` to ``category.xml``.
* Goal ``source-feature`` of ``tycho-source-feature-plugin`` is replaced by goal ``feature-source`` of ``tycho-source-plugin``.
* Parameter ``resolver`` of ``target-platform-configuration`` has been removed.

Known issues
------------

* On Linux the SWT browser of Eclipse 2022-03 needs WebKitGTK with the 4.0 API. Current Linux distributions only ship WebKitGTK 4.1, so the views **Web** and **Information** cannot be shown there ("Failed to create the part's controls").
