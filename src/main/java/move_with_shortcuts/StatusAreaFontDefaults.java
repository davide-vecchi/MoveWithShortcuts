/**
 * Created by Davide on 2026-11-30 .
 */
package move_with_shortcuts;


import jakarta.validation.constraints.NotNull;

import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static dutil.string.TextUtilities.NL2;
import static dutil.string.TextUtilities.dq;


// @formatter:off


/**
 * Resolves the font family and the point size of the GUI operation-detail area from the configured values, falling
 * back to the defaults.
 */
final class StatusAreaFontDefaults {


  /**
   * The font family used when no family is configured or the configured one is not installed on this system.
   */
  static final String DEFAULT_FAMILY = "Consolas";
  
  /**
   * The point size used when no size is configured or the configured one is out of range.
   */
  static final int DEFAULT_SIZE = 12;
  
  /**
   * The smallest accepted point size.
   */
  static final int MIN_SIZE = 6;
  
  /**
   * The largest accepted point size.
   */
  static final int MAX_SIZE = 72;
  
  
  /**
   * The outcome of resolving the operation-detail area's font.
   *
   * @param family The resolved font family.<br>
   *
   * @param size The resolved point size.<br>
   *
   * @param warning A warning when a configured value was unusable, or {@code null}.
   */
  record Resolution(@NotNull String family, int size, String warning) {}
  
  
  /**
   * Private constructor to prevent instantiation.
   */
  private StatusAreaFontDefaults() {}
  
  
  /**
   * Resolves the given configured values into a usable font family and point size, warning when they are unusable.
   *
   * @param configuredFamily The configured font family, or {@code null} when it is absent.<br>
   *
   * @param configuredSize The configured point size, or {@code null} when it is absent.
   *
   * @return The resolved font and an optional warning.
   */
  static Resolution resolveStatusAreaFont(String configuredFamily, Integer configuredSize) {
  
    final List<String> warnings = new ArrayList<>();
    
    final String family = resolveFamily(configuredFamily, warnings);
    
    final int size = resolveSize(configuredSize, warnings);
    
    final String warning;
    
    if (warnings.isEmpty()) {
    
      warning = null;
    }
    else {
    
      warning = String.join(NL2, warnings);
    }
    final Resolution result = new Resolution(family, size, warning);
    
    return result;
  }
  
  /**
   * Resolves the given configured family, warning when it is blank or not installed.
   *
   * @param configuredFamily The configured font family, or {@code null} when it is absent.<br>
   *
   * @param warnings The list that collects the warnings.
   *
   * @return The resolved family.
   */
  private static String resolveFamily(String configuredFamily, @NotNull List<String> warnings) {
  
    final String result;
    
    if (configuredFamily == null) {
    
      result = DEFAULT_FAMILY;
    }
    else if (configuredFamily.isBlank()) {
    
      warnings.add("The configured font family is blank; using " + dq(DEFAULT_FAMILY) + ".");
      
      result = DEFAULT_FAMILY;
    }
    else {
    
      final String trimmedFamily = configuredFamily.strip();
      
      if (isInstalled(trimmedFamily)) {
      
        result = trimmedFamily;
      }
      else {
      
        warnings.add("The configured font family " + dq(trimmedFamily) + " is not installed on this system; using "
                     + dq(DEFAULT_FAMILY) + ".");
                     
        result = DEFAULT_FAMILY;
      }
    }
    return result;
  }
  
  /**
   * Resolves the given configured size, warning when it is outside the accepted range.
   *
   * @param configuredSize The configured point size, or {@code null} when it is absent.<br>
   *
   * @param warnings The list that collects the warnings.
   *
   * @return The resolved size.
   */
  private static int resolveSize(Integer configuredSize, @NotNull List<String> warnings) {
  
    final int result;
    
    if (configuredSize == null) {
    
      result = DEFAULT_SIZE;
    }
    else {
    
      final int size = configuredSize.intValue();
      
      if (size < MIN_SIZE || size > MAX_SIZE) {
      
        warnings.add("The configured font size " + size + " is outside the accepted range " + MIN_SIZE + "-"
                     + MAX_SIZE + "; using " + DEFAULT_SIZE + ".");
                     
        result = DEFAULT_SIZE;
      }
      else {
      
        result = size;
      }
    }
    return result;
  }
  
  /**
   * Tells whether the given family is installed on this system, comparing the names case-insensitively.
   *
   * @param family The font family to look for.
   *
   * @return Whether the family is installed.
   */
  private static boolean isInstalled(@NotNull String family) {
  
    final String[] installedFamilies = GraphicsEnvironment.getLocalGraphicsEnvironment()
                                                         .getAvailableFontFamilyNames();
                                                         
    final boolean result = Arrays.stream(installedFamilies)
                                 .anyMatch(installed -> installed.equalsIgnoreCase(family));
                                 
    return result;
  }
  
}
