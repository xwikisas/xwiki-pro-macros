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

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.xwiki.officeimporter.converter.OfficeConverter;
import org.xwiki.officeimporter.converter.OfficeConverterException;
import org.xwiki.officeimporter.converter.OfficeConverterResult;
import org.xwiki.officeimporter.server.OfficeServer;
import org.xwiki.test.junit5.XWikiTempDir;
import org.xwiki.test.junit5.mockito.ComponentTest;
import org.xwiki.test.junit5.mockito.InjectMockComponents;
import org.xwiki.test.junit5.mockito.MockComponent;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test for {@link OfficeThumbnailGeneratorUtils}.
 *
 * @version $Id$
 */
@ComponentTest
class OfficeThumbnailGeneratorUtilsTest
{
    private static final String OUTPUT_FILE_NAME = "thumbnail.jpg";

    private static final String JPEG_MEDIA_TYPE = "image/jpeg";

    private static final String DOCX_MEDIA_TYPE =
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private static final byte[] JPEG_CONTENT = new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF };

    private final InputStream input = new ByteArrayInputStream("test".getBytes());

    @InjectMockComponents
    private OfficeThumbnailGeneratorUtils officeUtils;

    @MockComponent
    private OfficeServer officeServer;

    @Mock
    private OfficeConverter officeConverter;

    @Mock
    private OfficeConverterResult conversionResult;

    @XWikiTempDir
    private File tmpDir;

    @BeforeEach
    void setUp() throws Exception
    {
        when(this.officeServer.getState()).thenReturn(OfficeServer.ServerState.CONNECTED);
        when(this.officeServer.getConverter()).thenReturn(this.officeConverter);
        when(this.officeConverter.isConversionSupported(DOCX_MEDIA_TYPE, JPEG_MEDIA_TYPE)).thenReturn(true);

        File outputFile = new File(this.tmpDir, OUTPUT_FILE_NAME);
        Files.write(outputFile.toPath(), JPEG_CONTENT);
        when(this.conversionResult.getOutputFile()).thenReturn(outputFile);
    }

    @Test
    void getImageBytes() throws Exception
    {
        when(this.officeConverter.convertDocument(Map.of("input.docx", this.input), "input.docx",
            OUTPUT_FILE_NAME)).thenReturn(this.conversionResult);

        assertArrayEquals(JPEG_CONTENT,
            this.officeUtils.getImageBytes(this.input, "My report (final).docx", DOCX_MEDIA_TYPE));
        verify(this.conversionResult).close();
    }

    @Test
    void getImageBytesWithUnsafeExtension() throws Exception
    {
        when(this.officeConverter.convertDocument(Map.of("input", this.input), "input", OUTPUT_FILE_NAME)).thenReturn(
            this.conversionResult);

        assertArrayEquals(JPEG_CONTENT, this.officeUtils.getImageBytes(this.input, "test.do/../cx", DOCX_MEDIA_TYPE));
    }

    @Test
    void getImageBytesWhenConversionNotSupported() throws Exception
    {
        OfficeConverterException exception = assertThrows(OfficeConverterException.class,
            () -> this.officeUtils.getImageBytes(this.input, "test.zip", "application/zip"));
        assertEquals("The conversion of [test.zip] with media type [application/zip] to JPEG is not supported.",
            exception.getMessage());
        verify(this.officeConverter, never()).convertDocument(any(), any(), any());
    }

    @Test
    void getImageBytesWhenOfficeServerNotConnected() throws Exception
    {
        when(this.officeServer.getState()).thenReturn(OfficeServer.ServerState.NOT_CONNECTED);

        OfficeConverterException exception = assertThrows(OfficeConverterException.class,
            () -> this.officeUtils.getImageBytes(this.input, "test.docx", DOCX_MEDIA_TYPE));
        assertEquals("Office server is not connected.", exception.getMessage());
        verify(this.officeConverter, never()).convertDocument(any(), any(), any());
    }
}
