/* Image Georeferencing
 *
 * Axios Engineering
 *      http://www.axios.es
 *
 * (C) 2011, Axios Engineering S.L. (Axios)
 *
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License v1.0
 * (http://www.eclipse.org/legal/epl-v10.html), and the Axios BSD
 * License v1.0 (http://udig.refractions.net/files/asd3-v10.html).
 */
package org.locationtech.udig.image.georeferencing.internal.process;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.io.Serializable;
import java.util.Arrays;

import org.eclipse.swt.graphics.Point;

import org.locationtech.jts.geom.Coordinate;

/**
 * Stores valuable info about each mark or dot.
 *
 * It informs its {@link PropertyChangeListener}s about actions like new mark, mark modified or mark deleted.
 *
 * @author Mauricio Pazos (www.axios.es)
 * @author Aritz Davila (www.axios.es)
 *
 * @since 1.3.3
 *
 */
final class MarkModelImpl implements Serializable, MarkModel {

    private static final long serialVersionUID = 4462169346430911665L;
    private int xImage, yImage;
    private Double xCoord = Double.NaN, yCoord = Double.NaN;
    private String ID;

    private final PropertyChangeSupport changeSupport = new PropertyChangeSupport(this);

    /**
     * Constructor. The given string will be the marks ID.
     *
     * @param newMarkID
     *            The ID of the mark.
     */
    public MarkModelImpl(String newMarkID) {

        this.ID = newMarkID;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#getXImage()
     */
    public int getXImage() {
        return xImage;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#setXImage(int)
     */
    public void setXImage(int xImage) {
        this.xImage = xImage;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#getYImage()
     */
    public int getYImage() {
        return yImage;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#setYImage(int)
     */
    public void setYImage(int yImage) {
        this.yImage = yImage;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#getXCoord()
     */
    public Double getXCoord() {
        return xCoord;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#setXCoord(java.lang.Double)
     */
    public void setXCoord(Double xCoord) {
        this.xCoord = xCoord;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#getYCoord()
     */
    public Double getYCoord() {
        return yCoord;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#setYCoord(java.lang.Double)
     */
    public void setYCoord(Double yCoord) {
        this.yCoord = yCoord;
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#getID()
     */
    public String getID() {

        return this.ID;
    }

    /*
     * (non-Javadoc)
     *
     * @see
     * org.locationtech.udig.image.georeferencing.internal.process.Mark#initializeImagePosition(org.eclipse.swt.graphics
     * .Point)
     */
    public void initializeImagePosition(Point point) {

        this.xImage = point.x;
        this.yImage = point.y;

        fireChange(MarkModelChange.NEW);
    }

    /*
     * (non-Javadoc)
     *
     * @see
     * org.locationtech.udig.image.georeferencing.internal.process.Mark#updateImagePosition(org.eclipse.swt.graphics.
     * Point)
     */
    public void updateImagePosition(Point point) {

        this.xImage = point.x;
        this.yImage = point.y;

        fireChange(MarkModelChange.MODIFY);
    }

    /*
     * (non-Javadoc)
     *
     * @see
     * org.locationtech.udig.image.georeferencing.internal.process.Mark#updateCoordinatePosition(org.locationtech.jts.
     * geom.Coordinate)
     */
    public void updateCoordinatePosition(Coordinate coord) {

        this.xCoord = coord.x;
        this.yCoord = coord.y;

        fireChange(MarkModelChange.MODIFY);
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#getImagePosition()
     */
    public Point getImagePosition() {

        return new Point(xImage, yImage);
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#delete()
     */
    public void delete() {

        fireChange(MarkModelChange.DELETE);
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#hashCode()
     */
    @Override
    public int hashCode() {

        return this.getID().hashCode();
    }

    /*
     * (non-Javadoc)
     *
     * @see org.locationtech.udig.image.georeferencing.internal.process.Mark#toString()
     */
    @Override
    public String toString() {

        StringBuilder builder = new StringBuilder(getID());
        builder.append(";"); //$NON-NLS-1$
        builder.append(getXImage());
        builder.append(";"); //$NON-NLS-1$
        builder.append(getYImage());
        builder.append(";"); //$NON-NLS-1$
        builder.append(getXCoord());
        builder.append(";"); //$NON-NLS-1$
        builder.append(getYCoord());

        return builder.toString();
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {

        synchronized (changeSupport) {
            if (!Arrays.asList(changeSupport.getPropertyChangeListeners()).contains(listener)) {
                changeSupport.addPropertyChangeListener(listener);
            }
        }
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {

        changeSupport.removePropertyChangeListener(listener);
    }

    private void fireChange(MarkModelChange change) {

        changeSupport.firePropertyChange(CHANGE_PROPERTY, null, change);
    }

}
