/**
 * Created by Davide on 2026-11-30 .
 */
package move_with_shortcuts;


import org.testng.Assert;
import org.testng.annotations.Test;

import java.awt.GraphicsEnvironment;
import java.util.Locale;


// @formatter:off


/**
 * Tests for {@link StatusAreaFontDefaults}.
 */
public class StatusAreaFontDefaultsTest {


  /**
   * Tests that absent values resolve to the default family and size without a warning.
   */
  @Test
  void absentValuesUseDefaults() {
  
    final StatusAreaFontDefaults.Resolution resolution =
                                    StatusAreaFontDefaults.resolveStatusAreaFont(null, null);
                                    
    Assert.assertEquals(resolution.family(), StatusAreaFontDefaults.DEFAULT_FAMILY);
    
    Assert.assertEquals(resolution.size(), StatusAreaFontDefaults.DEFAULT_SIZE);
    
    Assert.assertNull(resolution.warning());
  }
  
  /**
   * Tests that an installed family is used and that it matches case-insensitively.
   */
  @Test
  void installedFamilyIsUsedCaseInsensitively() {
  
    final String installedFamily = installedFamily();
    
    final String upperCaseFamily = installedFamily.toUpperCase(Locale.ROOT);
    
    final StatusAreaFontDefaults.Resolution upperCaseResolution =
                                    StatusAreaFontDefaults.resolveStatusAreaFont(upperCaseFamily, null);
                                    
    Assert.assertEquals(upperCaseResolution.family(), upperCaseFamily);
    
    Assert.assertNull(upperCaseResolution.warning());
    
    final StatusAreaFontDefaults.Resolution lowerCaseResolution =
                                    StatusAreaFontDefaults.resolveStatusAreaFont(installedFamily.toLowerCase(Locale.ROOT), null);
                                    
    Assert.assertEquals(lowerCaseResolution.family(), installedFamily.toLowerCase(Locale.ROOT));
    
    Assert.assertNull(lowerCaseResolution.warning());
  }
  
  /**
   * Tests that the configured family is trimmed.
   */
  @Test
  void configuredFamilyIsTrimmed() {
  
    final StatusAreaFontDefaults.Resolution resolution =
                                    StatusAreaFontDefaults.resolveStatusAreaFont("  " + StatusAreaFontDefaults.DEFAULT_FAMILY + "  "
                                                                               , null);
                                                                               
    Assert.assertEquals(resolution.family(), StatusAreaFontDefaults.DEFAULT_FAMILY);
    
    Assert.assertNull(resolution.warning());
  }
  
  /**
   * Tests that an unknown family falls back to the default family with a warning.
   */
  @Test
  void unknownFamilyFallsBack() {
  
    final StatusAreaFontDefaults.Resolution resolution =
                                    StatusAreaFontDefaults.resolveStatusAreaFont("No Such Font Family 4711", null);
                                    
    Assert.assertEquals(resolution.family(), StatusAreaFontDefaults.DEFAULT_FAMILY);
    
    Assert.assertNotNull(resolution.warning());
    
    Assert.assertTrue(resolution.warning().contains("No Such Font Family 4711"));
  }
  
  /**
   * Tests that a blank family falls back to the default family with a warning.
   */
  @Test
  void blankFamilyFallsBack() {
  
    final StatusAreaFontDefaults.Resolution resolution = StatusAreaFontDefaults.resolveStatusAreaFont("  ", null);
    
    Assert.assertEquals(resolution.family(), StatusAreaFontDefaults.DEFAULT_FAMILY);
    
    Assert.assertNotNull(resolution.warning());
  }
  
  /**
   * Tests that the accepted range's bounds and an in-range size are used without a warning.
   */
  @Test
  void sizeWithinRangeIsUsed() {
  
    final int[] sizes = { StatusAreaFontDefaults.MIN_SIZE, 24, StatusAreaFontDefaults.MAX_SIZE };
    
    for (final int size : sizes) {
    
      final StatusAreaFontDefaults.Resolution resolution = StatusAreaFontDefaults.resolveStatusAreaFont(null, size);
      
      Assert.assertEquals(resolution.size(), size);
      
      Assert.assertNull(resolution.warning());
    }
  }
  
  /**
   * Tests that sizes outside the accepted range fall back to the default size with a warning.
   */
  @Test
  void sizeOutsideRangeFallsBack() {
  
    final int[] sizes = { StatusAreaFontDefaults.MIN_SIZE - 1, 0, StatusAreaFontDefaults.MAX_SIZE + 1 };
    
    for (final int size : sizes) {
    
      final StatusAreaFontDefaults.Resolution resolution = StatusAreaFontDefaults.resolveStatusAreaFont(null, size);
      
      Assert.assertEquals(resolution.size(), StatusAreaFontDefaults.DEFAULT_SIZE);
      
      Assert.assertNotNull(resolution.warning());
    }
  }
  
  /**
   * Tests that two unusable values produce two warnings, one per value.
   */
  @Test
  void twoUnusableValuesProduceTwoWarnings() {
  
    final StatusAreaFontDefaults.Resolution resolution =
                                    StatusAreaFontDefaults.resolveStatusAreaFont("No Such Font Family 4711", 100);
                                    
    Assert.assertEquals(resolution.family(), StatusAreaFontDefaults.DEFAULT_FAMILY);
    
    Assert.assertEquals(resolution.size(), StatusAreaFontDefaults.DEFAULT_SIZE);
    
    Assert.assertNotNull(resolution.warning());
    
    Assert.assertTrue(resolution.warning().contains("No Such Font Family 4711"));
    
    Assert.assertTrue(resolution.warning().contains("100"));
  }
  
  /**
   * Returns an installed font family.
   *
   * @return The first installed family, or the default family when none is reported.
   */
  private static String installedFamily() {
  
    final String[] installedFamilies = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                         .getAvailableFontFamilyNames();
                                                         
    final String result = installedFamilies.length > 0 ? installedFamilies[0]
                                                       : StatusAreaFontDefaults.DEFAULT_FAMILY;
                                                       
    return result;
  }
  
}
