/**
 *
 */
package org.locationtech.udig.catalog.internal.shp;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

import org.eclipse.core.runtime.IStatus;
import org.geotools.data.FeatureSource;
import org.geotools.data.ResourceInfo;
import org.geotools.feature.FeatureIterator;
import org.geotools.geometry.jts.ReferencedEnvelope;
import org.locationtech.jts.geom.Envelope;
import org.locationtech.udig.catalog.CatalogPlugin;
import org.locationtech.udig.catalog.IGeoResourceInfo;
import org.locationtech.udig.catalog.shp.internal.Messages;
import org.opengis.feature.simple.SimpleFeature;
import org.opengis.feature.simple.SimpleFeatureType;
import org.opengis.referencing.crs.CoordinateReferenceSystem;

class ShpGeoResourceInfo extends IGeoResourceInfo {
	private final ShpGeoResourceImpl shpResource;
	private SimpleFeatureType featureType = null;
    private ResourceInfo header;

	/**
	 * Connect to Shapefile and grab header information.
	 *
	 * @param shpGeoResourceImpl
	 * @throws IOException
	 */
	ShpGeoResourceInfo( ShpGeoResourceImpl shpGeoResourceImpl ) throws IOException {
        shpResource = shpGeoResourceImpl;
        featureType = shpResource.parent.getDS(null).getFeatureSource().getSchema();
        try {
            FeatureSource<SimpleFeatureType, SimpleFeature> source = shpResource.parent.getDS(null)
                    .getFeatureSource();
            header = source.getInfo();
            bounds = header.getBounds();

            Envelope tmpBounds = source.getBounds();
            if (tmpBounds instanceof ReferencedEnvelope) {
                bounds = (ReferencedEnvelope) tmpBounds;
            }
            if (tmpBounds != null) {
                bounds = new ReferencedEnvelope(tmpBounds, getCRS());
            }

            if (bounds == null) {
                bounds = new ReferencedEnvelope(new Envelope(), getCRS());
                FeatureIterator<SimpleFeature> iter = source.getFeatures().features();
                try {
                    while( iter.hasNext() ) {
                        SimpleFeature element = iter.next();
                        if (bounds.isNull())
                            bounds.init(element.getBounds());
                        else
                            bounds.include(element.getBounds());
                    }
                } finally {
                    iter.close();
                }
            }
        } catch (Exception e) {
            CatalogPlugin
                    .getDefault()
                    .getLog()
                    .log(
                            new org.eclipse.core.runtime.Status(
                                    IStatus.WARNING,
                                    "org.locationtech.udig.catalog", 0, Messages.ShpGeoResourceImpl_error_layer_bounds, e)); //$NON-NLS-1$
            bounds = new ReferencedEnvelope(new Envelope(), getCRS());
        }

        String namespaceURI = featureType.getName().getNamespaceURI();
        if (isEmpty(namespaceURI)) {
            keywords = new String[] { ".shp", "Shapefile", //$NON-NLS-1$ //$NON-NLS-2$
                    featureType.getName().getLocalPart() };
        } else {
            keywords = new String[] { ".shp", "Shapefile", //$NON-NLS-1$ //$NON-NLS-2$
                    featureType.getName().getLocalPart(), namespaceURI };
        }

        title = featureType.getName().getLocalPart();
        title = title.replace('_', ' ');
		title = title.replace("%20", " ");
        title = title.trim();
    }

    @Override
    public CoordinateReferenceSystem getCRS() {
        return featureType.getCoordinateReferenceSystem();
    }

    @Override
    public String getName() {
        return featureType.getName().getLocalPart();
    }

    @Override
    public URI getSchema() {
        String namespaceURI = featureType.getName().getNamespaceURI();
        if (isEmpty(namespaceURI)) {
            // shapefiles usually have no namespace (see issue #678)
            return null;
        }
        try {
            return new URI(namespaceURI);
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }

    @Override
    public String getTitle() {
        return title;
    }

    /**
     * Description of shapefile contents.
     *
     * @return description of Shapefile Contents
     */
    public SimpleFeatureType getFeatureType(){
    	return featureType;
    }
}
