.. _what_is_new_3_0:

What is new for uDig 3.0
========================

This is a release candidate, prior to the creation of a stable 3.0.x series. uDig 3.0 provides the same API as uDig 2.3 but runs on an updated runtime and is based on GeoTools 29. Please consult :ref:`what_is_new_3_0_upgrade_notes` in case you are using SDK to build your own geospatial application with uDig.

.. contents:: :local:
   :depth: 1

Improvements and Fixes
----------------------
* `#616 <https://github.com/locationtech/udig-platform/issues/616>`_ : fixed NullPointerException in CommandManager if undo or redo is executed in the calling thread

Updated 3rd-party Dependencies
------------------------------

uDig has been updated to Eclipse Platform Release 2022-03 and Tycho 2.7.5 (`#686 <https://github.com/locationtech/udig-platform/pull/686>`_). Java 11 is required to build and run uDig from now on, Java 8 is not supported anymore.

uDig is based on **GeoTools 29.6** (previously 22.1). It comes with:

* JTS 1.19.0 (previously 1.16.1)
* imageio-ext 1.4.7 (previously 1.3.2)
* Units of Measurement 2 (JSR 385, Indriya 2.1.3) instead of JSR 363 (``tec.uom.se``)
* Guava 32.0.0 and Apache Commons IO 2.10.0 in the target platform, as required by GeoTools 29

The JDBC drivers for Oracle and DB2 are still not shipped with uDig.

Removed Plug-ins
----------------

GeoTools 29 does not provide the ArcSDE and the validation modules anymore, so the following plug-ins have been removed:

* ``org.locationtech.udig.catalog.arcsde``: ArcSDE connections in the catalog, the **Add Data** wizard and the preferences
* ``org.locationtech.udig.validation``: the **Validation** operation (only part of the unstable feature)

.. _what_is_new_3_0_upgrade_notes:

Upgrade notes for SDK users
---------------------------

The uDig API is the same as in uDig 2.3, so applications and plug-ins based on the uDig SDK usually need changes to their build and runtime environment only:

* **Java 11** is required. Set ``Bundle-RequiredExecutionEnvironment: JavaSE-11`` in your bundles and the compiler compliance level of your IDE to 11.
* **Target platform** has to be based on Eclipse Release 2022-03, see the uDig target definition ``extras/org.locationtech.udig.target``.
* **Bundle dependencies** to uDig bundles with a lower bound of ``bundle-version="2.3.0"`` are still valid.
* **Java Advanced Imaging and ImageIO** are shipped as bundles with uDig, a Java installation with JAI and ImageIO installed into the JRE is not required anymore.
* **Internal Eclipse APIs** might have been changed or removed with Eclipse 2022-03. For example ``org.eclipse.ui.internal.dialogs.DialogUtil.removeAccel(String)`` does not exist anymore, use ``org.eclipse.jface.action.LegacyActionTools.removeMnemonics(String)`` instead.
* ``org.eclipse.core.runtime.Status`` created without message now uses the message of the given exception instead of an empty string.

**GeoTools 29** changes some APIs, see the `GeoTools upgrade guide <https://docs.geotools.org/stable/userguide/welcome/upgrade.html>`_ for versions 23 to 29. Classes used by uDig moved as follows:

* ``org.geotools.data.ows.HTTPClient`` and ``HTTPResponse`` to ``org.geotools.http``
* ``org.locationtech.jts.geomgraph.Position`` and ``Quadrant`` to ``org.locationtech.jts.geom``
* ``tec.uom.se.quantity.Quantities`` to ``tech.units.indriya.quantity.Quantities``, ``tec.uom.se.unit.MetricPrefix`` to ``javax.measure.MetricPrefix``
* ``com.mysql.jdbc.jdbc2.optional.MysqlDataSource`` to ``com.mysql.cj.jdbc.MysqlDataSource`` (MySQL Connector/J 8), the driver class is ``com.mysql.cj.jdbc.Driver``

If you build your application with Tycho, please consider the following changes when updating from Tycho 1.x to Tycho 2.7.5:

* Maven 3.6.3 or newer is required.
* Packaging type ``eclipse-update-site`` is not supported anymore, use ``eclipse-repository`` and rename ``site.xml`` to ``category.xml``.
* Goal ``source-feature`` of ``tycho-source-feature-plugin`` is replaced by goal ``feature-source`` of ``tycho-source-plugin``.
* Parameter ``resolver`` of ``target-platform-configuration`` has been removed.
