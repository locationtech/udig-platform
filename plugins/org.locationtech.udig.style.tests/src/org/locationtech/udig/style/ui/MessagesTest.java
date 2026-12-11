/*
 *    uDig - User Friendly Desktop Internet GIS client
 *    http://udig.refractions.net
 *    (C) 2026, Refractions Research Inc.
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Refractions BSD
 * License v1.0 (http://udig.refractions.net/files/bsd3-v10.html).
 */
package org.locationtech.udig.style.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import org.junit.Test;
import org.locationtech.udig.style.ui.internal.Messages;

/**
 * The messages of the Style view (tool tips, labels) are loaded from the bundle's properties.
 */
public class MessagesTest {

    @Test
    public void testAllMessagesAreLoaded() throws Exception {
        int count = 0;
        for (Field field : Messages.class.getFields()) {
            if (field.getType() != String.class || !Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            String message = (String) field.get(null);
            assertNotNull(field.getName(), message);
            assertFalse(field.getName() + ": " + message, message.startsWith("NLS missing message")); //$NON-NLS-1$
            count++;
        }
        assertTrue("No messages found", count > 0); //$NON-NLS-1$
    }
}
