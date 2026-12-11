Plugin Debug and Tracing Support
~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~

Debug tracing support allows you to enable debugging during execution inside Eclipse and get more
information back. It allows you to pepper your code with helpful information and actions that are
not normally executed except while debugging.

The example used in this article is of a plug-in named "org.ossim.renderer" that contains some code
to render images. There is a need to print out information about those images while debugging, so
tracing support is desirable.

Adding debug tracing in your plug-in:
^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^

**.options file**

Create a file named ".options" in the root directory of your plug-in. (This should be in the same
directory as plugin.xml, .project and .classpath, and **not** the same directory as manifest.mf)

So:
 plugins/org.ossim.renderer/.options

::

    org.ossim.renderer/debug=true
    org.ossim.renderer/debug/rendering=true

Each entry is an entry for the tracing menu that is displayed in the Run.../Debug... dialog. They
are hierarchical, so the top element here is "debug" that has one child element, "rendering". If
"debug" is enabled when the program is being ran, rendering will be enabled too.

The value for each entry can be "true" or "false" and sets the default state for that tracing
option. True usually works fine.

Here you can see the debug and debug/rendering options in the Run... dialog:
 |image0|

That is really all that is required, but there are some recommendations to make using tracing
easier.

LoggingSupport
^^^^^^^^^^^^^^

There is no need to add your own ``isDebugging`` or ``trace`` methods to your Plugin class.
The ``LoggingSupport`` class of the **org.locationtech.udig.core** bundle (package
``org.locationtech.udig.core.logging``) provides them for every bundle. Just add the bundle
to your ``Require-Bundle`` (or the package to your ``Import-Package``) in the MANIFEST.MF
and pass the Plugin of your bundle as first parameter.

``LoggingSupport.isDebugging( plugin, trace )``
    Performs the Platform.getDebugOption true check on the provided trace. Returns true only if
    debugging is enabled for the plug-in (``org.ossim.renderer/debug=true``) **and** the trace
    option itself is "true".

``LoggingSupport.trace( plugin, message, e )``
    Outputs a message or an Exception to the standard output if the plug-in is debugging.

``LoggingSupport.trace( plugin, caller, message, e )``
    Same as above, the simple name of the caller class is added to the message.

``LoggingSupport.trace( plugin, traceID, caller, message, e )``
    Same as above, but only if the trace option ``traceID`` (see below) is enabled, too.

.. note::
   Older bundles still have static ``log``, ``trace`` and ``isDebugging`` methods in their
   Plugin or Activator class (for example ``ProjectPlugin.isDebugging( trace )``). Some of them
   are marked as ``@deprecated``. Do not copy this pattern, use ``LoggingSupport`` instead.

Trace contants class
^^^^^^^^^^^^^^^^^^^^

Create a constants class for your tracing constants. I used
 org.ossim.renderer.Trace:

::

    package org.ossim.renderer;



    /**
     * Constants for use with Eclipse tracing API.
     * Sample use:<pre><code>
     * import static org.ossim.renderer.Trace.RENDERING;
     * 
     * if( LoggingSupport.isDebugging( RendererPlugin.getDefault(), RENDERING ) ){
     *      System.out.println( "your message here" );
     * }
     * </code></pre>
     * </p>
     */
    public interface Trace {
        /** You may set this to "true" in your .options file */
        public static final String RENDERING =
            "org.ossim.renderer/debug/rendering"; //$NON-NLS-1$    
    }

Usage
~~~~~

That's it. Now you can use it:

::

    int width = Math.abs(max.x - min.x);
    int height = Math.abs(max.y - min.y);

    if (LoggingSupport.isDebugging(RendererPlugin.getDefault(), Trace.RENDERING)) {
        System.out.println("Width: " + width + ", height: " + height);
    }

Or, if you just want to write a message to the standard output while the trace option is enabled:

::

    LoggingSupport.trace(RendererPlugin.getDefault(), Trace.RENDERING, getClass(),
            "Width: " + width + ", height: " + height, null);

To write messages that are always visible in the Error Log View, see
:doc:`coding_conventions` (Logging in Bundles).

.. |image0| image:: /images/plugin_debug_and_tracing_support/tracing.jpg
