/* uDig - User Friendly Desktop Internet GIS client
 * http://udig.refractions.net
 * (C) 2004, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.catalog;

import static org.geotools.data.postgis.PostgisNGDataStoreFactory.SCHEMA;

import java.io.IOException;
import java.io.Serializable;
import java.lang.ref.Cleaner;
import java.net.MalformedURLException;
import java.net.URL;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import org.locationtech.udig.catalog.internal.postgis.PostgisPlugin;
import org.locationtech.udig.catalog.service.database.TableDescriptor;
import org.locationtech.udig.core.internal.CorePlugin;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.jface.resource.ImageDescriptor;
import org.geotools.data.postgis.PostgisNGDataStoreFactory;
import org.geotools.jdbc.JDBCDataStore;

/**
 * A Folder that represents a schema in a postgis folder. Its members are the tables and are featurestores. This
 * resolves to a PostgisDataStore
 *
 * @author jesse
 *
 * @since 1.1.0
 */
public class PostgisSchemaFolder implements IResolveFolder {

    private static final Cleaner CLEANER = Cleaner.create();

    private final String schema;
    private final ArrayList<IResolve> members;
    private final PostgisService2 service;
    private final URL identifier;
    private HashMap<String, Serializable> params;
    /** Shared with the cleaner, which disposes the data store if the folder was not disposed. */
    private final DisposeState state = new DisposeState();

    public PostgisSchemaFolder(PostgisService2 service, String schema, Collection<TableDescriptor> descriptors) {
        state.trace = new Exception("Creating folder"); //$NON-NLS-1$
        CLEANER.register(this, state);
        this.service = service;
        this.schema = schema;

        try {
            URL identifier2 = service.getIdentifier();
            identifier = new URL(identifier2, identifier2.toExternalForm() + "#" + schema, CorePlugin.RELAXED_HANDLER); //$NON-NLS-1$
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("The service URL must not contain a #", e); //$NON-NLS-1$
        }

        HashMap<String, Serializable> params = new HashMap<String, Serializable>(service.getConnectionParams());
        params.put(SCHEMA.key, schema);
        this.params = params;
        members = new ArrayList<IResolve>();

        for (TableDescriptor tableDescriptor : descriptors) {
            PostgisGeoResource2 resource2 = new PostgisGeoResource2(service, this, tableDescriptor);
            members.add(resource2);
        }
    }

    public ImageDescriptor getIcon(IProgressMonitor monitor) {
        return null;
    }

    public String getTitle() {
        return schema;
    }

    public <T> boolean canResolve(Class<T> adaptee) {
        boolean isResolveFolder = adaptee.isAssignableFrom(IResolveFolder.class);
        boolean isIService = adaptee.isAssignableFrom(IService.class);
        boolean isConnection = adaptee.isAssignableFrom(Connection.class);
        boolean isDataStore = adaptee.isAssignableFrom(JDBCDataStore.class);
        IResolveManager resolveManager = CatalogPlugin.getDefault().getResolveManager();
        return isResolveFolder || isIService || isConnection || isDataStore || resolveManager.canResolve(this, adaptee);
    }

    public void dispose(IProgressMonitor monitor) {
        synchronized (state) {
            state.trace = null;
            if (state.datastore != null) {
                state.datastore.dispose();
            }
        }
    }

    public URL getIdentifier() {
        return identifier;
    }

    public ID getID() {
        return new ID(getIdentifier());
    }

    public Throwable getMessage() {
        return null;
    }

    public Status getStatus() {
        return Status.CONNECTED;
    }

    public List<IResolve> members(IProgressMonitor monitor) throws IOException {
        return Collections.unmodifiableList(members);
    }

    public IResolve parent(IProgressMonitor monitor) throws IOException {
        return service;
    }

    public <T> T resolve(Class<T> adaptee, IProgressMonitor monitor) throws IOException {
        if (adaptee == null)
            return null;
        if (adaptee.isAssignableFrom(IResolveFolder.class))
            return adaptee.cast(this);
        if (adaptee.isAssignableFrom(IService.class))
            return adaptee.cast(service);
        if (adaptee.isAssignableFrom(JDBCDataStore.class)) {
            return adaptee.cast(getDataStore());
        }
        if (adaptee.isAssignableFrom(Connection.class)) {
            return service.resolve(adaptee, monitor);
        }

        return CatalogPlugin.getDefault().getResolveManager().resolve(this, adaptee, monitor);
    }

    public JDBCDataStore getDataStore() throws IOException {
        synchronized (state) {
            if (state.datastore == null) {
                PostgisNGDataStoreFactory factory = PostgisServiceExtension2.getFactory();
                state.datastore = factory.createDataStore(params);
            }
            return state.datastore;
        }
    }

    /**
     * The data store of the folder and where the folder was created. If the folder is no longer used without a call to
     * {@link PostgisSchemaFolder#dispose(IProgressMonitor)}, the cleaner logs where it was created and disposes the
     * data store. It must not reference the folder itself, otherwise the folder is never cleaned up.
     */
    private static final class DisposeState implements Runnable {
        private Exception trace;

        private JDBCDataStore datastore;

        @Override
        public synchronized void run() {
            if (trace != null) {
                // uh oh not disposed!
                PostgisPlugin.log("PostgisSchemaFolder was not disposed!", trace); //$NON-NLS-1$
                if (datastore != null) {
                    datastore.dispose();
                }
            }
        }
    }

    public String getSchemaName() {
        return schema;
    }

    public IService getService(IProgressMonitor monitor) {
        return service;
    }

}
