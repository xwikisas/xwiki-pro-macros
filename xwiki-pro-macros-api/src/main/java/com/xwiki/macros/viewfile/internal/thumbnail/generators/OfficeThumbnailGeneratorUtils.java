/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package com.xwiki.macros.viewfile.internal.thumbnail.generators;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Map;
import java.util.regex.Pattern;

import javax.inject.Inject;
import javax.inject.Singleton;

import org.apache.commons.io.FilenameUtils;
import org.xwiki.component.annotation.Component;
import org.xwiki.officeimporter.converter.OfficeConverter;
import org.xwiki.officeimporter.converter.OfficeConverterException;
import org.xwiki.officeimporter.converter.OfficeConverterResult;
import org.xwiki.officeimporter.server.OfficeServer;
import org.xwiki.stability.Unstable;

/**
 * Office thumbnail generator utility methods.
 *
 * @version $Id$
 * @since 1.29.0
 */
@Component(roles = OfficeThumbnailGeneratorUtils.class)
@Singleton
@Unstable
public class OfficeThumbnailGeneratorUtils
{
    private static final String INPUT_FILE_NAME = "input";

    private static final String OUTPUT_FILE_NAME = "thumbnail.jpg";

    private static final String OUTPUT_MEDIA_TYPE = "image/jpeg";

    private static final Pattern SAFE_EXTENSION = Pattern.compile("^[a-zA-Z0-9]{1,20}$");

    @Inject
    private OfficeServer officeServer;

    /**
     * Check if the office server is connected to the instance.
     *
     * @return {@code true} if the office server is connected, or {@code false} otherwise.
     */
    public boolean isOfficeServerConnected()
    {
        this.officeServer.refreshState();
        return this.officeServer.getState() == OfficeServer.ServerState.CONNECTED;
    }

    /**
     * Convert a given {@link InputStream} to a JPEG file, using the office server.
     *
     * @param is content that needs to be converted
     * @param fileName the name of the file that needs to be converted, used to determine the input format
     * @param mediaType the media type of the file that needs to be converted
     * @return the result of the conversion to JPEG
     * @throws OfficeConverterException if any error occurs during the conversion, if the conversion is not supported
     *     or if the server is not connected
     * @throws IOException if the result of the conversion cannot be read
     * @since 1.33.2
     */
    public byte[] getImageBytes(InputStream is, String fileName, String mediaType)
        throws OfficeConverterException, IOException
    {
        if (!isOfficeServerConnected()) {
            throw new OfficeConverterException("Office server is not connected.");
        }
        OfficeConverter converter = this.officeServer.getConverter();
        if (!converter.isConversionSupported(mediaType, OUTPUT_MEDIA_TYPE)) {
            throw new OfficeConverterException(
                String.format("The conversion of [%s] with media type [%s] to JPEG is not supported.", fileName,
                    mediaType));
        }

        String inputFileName = getSafeInputFileName(fileName);
        // Closing the conversion result deletes its temporary files.
        try (OfficeConverterResult result = converter.convertDocument(Map.of(inputFileName, is), inputFileName,
            OUTPUT_FILE_NAME))
        {
            return Files.readAllBytes(result.getOutputFile().toPath());
        }
    }

    /**
     * Only keep the file name extension, which is needed to determine the input document format.
     */
    private String getSafeInputFileName(String fileName)
    {
        String extension = FilenameUtils.getExtension(fileName);
        if (extension != null && SAFE_EXTENSION.matcher(extension).matches()) {
            return INPUT_FILE_NAME + '.' + extension;
        }
        return INPUT_FILE_NAME;
    }
}
