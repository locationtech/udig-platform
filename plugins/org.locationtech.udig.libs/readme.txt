uDIG Application
----------------
This java project is used to share common dependencies
between the plug-ins comprising the uDig Application.

The 3rd-party libraries (e.g. GeoTools) are not part of the
git repository. They are downloaded with Maven into the lib
and lib-src folders of this project by pom-libs.xml.

To download the libraries, you will need Maven installed and
on your PATH. Run in the root folder of the repository:
  >> mvn clean install -f pom-libs.xml

To download the libraries of this project only, run in this
folder:
  >> mvn install -f pom-libs.xml

To clean the lib and lib-src directories of this project:
  >> mvn clean -f pom-libs.xml

Afterwards refresh the org.locationtech.udig.libs project in
Eclipse.

To customize the Maven repositories used for the download,
modify pom-libs.xml in the root folder - this is very helpful if you are building
uDig in other parts of the world. Maven uses your local maven
repository as well as downloading files.

See docs/devel/en/building_with_maven.rst for details.
