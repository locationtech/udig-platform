/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2026, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.info.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.awt.image.BufferedImage;
import java.io.File;
import java.net.URL;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jface.preference.IPreferenceNode;
import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.window.SameShellProvider;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.PropertyDialogAction;
import org.geotools.coverage.grid.GridCoverage2D;
import org.geotools.coverage.grid.GridCoverageFactory;
import org.geotools.data.simple.SimpleFeatureSource;
import org.geotools.gce.geotiff.GeoTiffWriter;
import org.geotools.geometry.jts.ReferencedEnvelope;
import org.geotools.referencing.crs.DefaultGeographicCRS;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.locationtech.udig.AbstractProjectUITestCase;
import org.locationtech.udig.catalog.IGeoResource;
import org.locationtech.udig.catalog.IService;
import org.locationtech.udig.catalog.internal.geotiff.GeoTiffServiceExtension;
import org.locationtech.udig.project.internal.Layer;
import org.locationtech.udig.project.internal.Map;
import org.locationtech.udig.project.tests.support.MapTests;
import org.locationtech.udig.project.ui.ApplicationGIS;
import org.locationtech.udig.project.ui.internal.LayersView;
import org.locationtech.udig.project.ui.internal.ProjectExplorer;
import org.locationtech.udig.ui.tests.support.UDIGTestUtil;

/**
 * The properties of a layer (Layers view > context menu > Properties) must show the Information
 * page only if the resource of the layer provides features. The enablement of the property pages
 * must be evaluated without logging an error.
 */
public class InfoPropertyPageTest extends AbstractProjectUITestCase {

    private static final String RESOURCE_PAGE = "org.locationtech.udig.catalog.ui.property.resourcePage"; //$NON-NLS-1$

    private static final String INFO_PAGE = "org.locationtech.udig.info.property.infoPage"; //$NON-NLS-1$

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private Layer featureLayer;

    private Layer rasterLayer;

    private Viewer viewer;

    @Before
    public void setUp() throws Exception {
        Map map = MapTests.createDefaultMap("infoPageType", 1, true, null); //$NON-NLS-1$
        featureLayer = map.getLayersInternal().get(0);
        rasterLayer = map.getLayerFactory().createLayer(createRasterResource());
        map.getLayersInternal().add(rasterLayer);

        IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
        // LayersView requires ProjectExplorer for its label provider
        page.showView(ProjectExplorer.ID);
        page.showView(LayersView.ID);
        ApplicationGIS.openMap(map, true);
        UDIGTestUtil.inDisplayThreadWait(5000, () -> LayersView.getViewer() != null
                && LayersView.getViewPart().getCurrentMap() == map, true);
        viewer = LayersView.getViewer();
        assertNotNull(viewer);
    }

    @Test
    public void testFeatureLayerShowsInfoPage() throws Exception {
        assertTrue(featureLayer.getGeoResource().canResolve(SimpleFeatureSource.class));

        IPreferenceNode resourcePage = openPropertiesAndGetResourcePage(featureLayer);

        assertNotNull("Information page expected for a feature layer", //$NON-NLS-1$
                resourcePage.findSubNode(INFO_PAGE));
    }

    @Test
    public void testRasterLayerDoesNotShowInfoPage() throws Exception {
        assertFalse(rasterLayer.getGeoResource().canResolve(SimpleFeatureSource.class));

        IPreferenceNode resourcePage = openPropertiesAndGetResourcePage(rasterLayer);

        assertNull("Information page not expected for a raster layer", //$NON-NLS-1$
                resourcePage.findSubNode(INFO_PAGE));
    }

    /**
     * Creates the properties dialog for the layer selected in LayersView, the same way as
     * LayersView does, and checks that nothing is logged as an error meanwhile.
     *
     * @return node of the Resource page, the parent of the Information page
     */
    private IPreferenceNode openPropertiesAndGetResourcePage(Layer layer) {
        viewer.setSelection(new StructuredSelection(layer));
        assertEquals(layer, ((StructuredSelection) viewer.getSelection()).getFirstElement());

        Shell shell = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
        PropertyDialogAction action = new PropertyDialogAction(new SameShellProvider(shell),
                viewer);

        // other threads (e.g. rendering) may log independently of the dialog
        final Thread displayThread = Thread.currentThread();
        final List<IStatus> errors = new CopyOnWriteArrayList<>();
        ILogListener listener = (status, plugin) -> {
            if (status.matches(IStatus.ERROR) && Thread.currentThread() == displayThread) {
                errors.add(status);
            }
        };

        PreferenceDialog dialog = null;
        Platform.addLogListener(listener);
        try {
            dialog = action.createDialog();
            assertNotNull("layer should have property pages", dialog); //$NON-NLS-1$
            IPreferenceNode resourcePage = dialog.getPreferenceManager().find(RESOURCE_PAGE);

            assertEquals("no errors should be logged", Collections.emptyList(), errors); //$NON-NLS-1$
            assertNotNull("Resource page expected", resourcePage); //$NON-NLS-1$
            return resourcePage;
        } finally {
            Platform.removeLogListener(listener);
            if (dialog != null) {
                dialog.close();
            }
        }
    }

    private IGeoResource createRasterResource() throws Exception {
        File file = folder.newFile("raster.tif"); //$NON-NLS-1$
        GridCoverage2D coverage = new GridCoverageFactory().create("raster", //$NON-NLS-1$
                new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB),
                new ReferencedEnvelope(0, 10, 0, 10, DefaultGeographicCRS.WGS84));
        GeoTiffWriter writer = new GeoTiffWriter(file);
        try {
            writer.write(coverage, null);
        } finally {
            writer.dispose();
        }

        URL url = file.toURI().toURL();
        GeoTiffServiceExtension extension = new GeoTiffServiceExtension();
        IService service = extension.createService(url, extension.createParams(url));
        assertNotNull("GeoTIFF service expected for " + url, service); //$NON-NLS-1$
        List<? extends IGeoResource> resources = service.resources(new NullProgressMonitor());
        assertEquals(1, resources.size());
        return resources.get(0);
    }
}
