/**
 * uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2004, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.project.internal.interceptor;

import java.io.IOException;

import org.geotools.data.FeatureSource;
import org.locationtech.udig.project.ILayer;
import org.locationtech.udig.project.IResourceInterceptor;
import org.locationtech.udig.project.internal.ProjectPlugin;
import org.opengis.feature.simple.SimpleFeature;
import org.opengis.feature.simple.SimpleFeatureType;

/**
 * If a cache flag is set in the layer style blackboard this interceptor will return a CacheFeatureSource wrapper.
 *
 * @author Jesse
 *
 * @since 1.1.0
 */
public class CacheInterceptor implements IResourceInterceptor<FeatureSource<SimpleFeatureType, SimpleFeature>> {

    /**
     * The key that is checked to see if a filter is on the Map Blackboard or the Layer Properties.
     */
    public static final String KEY = "org.locationtech.udig.style.cache"; //$NON-NLS-1$

    @Override
    public FeatureSource<SimpleFeatureType, SimpleFeature> run(ILayer layer,
            FeatureSource<SimpleFeatureType, SimpleFeature> resource,
            Class<? super FeatureSource<SimpleFeatureType, SimpleFeature>> requestedType) {

        Object prop = layer.getStyleBlackboard().get(KEY);
        if (prop == null) {
            prop = layer.getBlackboard().get(KEY);
        }
        if (prop instanceof Boolean && Boolean.TRUE.equals(prop)) {
            try {
                CachingFeatureSource cachingFeatureSource = (CachingFeatureSource) layer.getBlackboard().get("cache"); //$NON-NLS-1$
                if (cachingFeatureSource != null) {
                    return cachingFeatureSource;
                }
                cachingFeatureSource = new CachingFeatureSource(resource);
                layer.getBlackboard().put("cache", cachingFeatureSource); //$NON-NLS-1$
                return cachingFeatureSource;
            } catch (IOException e) {
                if (ProjectPlugin.getPlugin().isDebugging()) {
                    ProjectPlugin.getPlugin().log("Unable to cache " + resource + ":" + e.getLocalizedMessage()); //$NON-NLS-1$ //$NON-NLS-2$
                    e.printStackTrace();
                }
            }
        }
        return resource; // no wrapper needed
    }

}
