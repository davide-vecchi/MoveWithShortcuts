/**
 * Created by Davide on 2026-10-22 .
 */
package move_with_shortcuts;


import application.AAppContext;
import dutil.string.value_parser.BooleanStringParser;
import jakarta.validation.constraints.NotNull;

import java.io.File;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.CodeSource;
import java.util.Map;

import static dfile.file.FileUtilities.calcPath;
import static dfile.file.FileUtilities.getCanonicalPath;
import static dfile.file.FileUtilities.getCanonicalPathAsDescr;
import static dutil.object.ObjectUtilities.assertNull;
import static dutil.properties.PropertiesUtilities.readProperties;
import static dutil.properties.PropertiesUtilities.toMap;
import static dutil.string.TextUtilities.NL;
import static dutil.string.TextUtilities.NL2T;
import static dutil.string.TextUtilities.SLASH;
import static dutil.string.TextUtilities.dq;


/**
 * Reads the optional MWS configuration file, located next to the deployed JAR or, when running from the IDE, in the
 * module's resources.
 */
final class ShortcutsUpdaterConfig {


  /**
   * The name of the configuration file.
   */
  static final String CONFIG_FILE_NAME = "MoveWithShortcuts-Config.TXT";
  
  /**
   * A configuration map with no known parameter, used to let the parameters take their defaults when the configuration
   * file is absent or unusable; {@code AParams} does not accept an empty map.
   */
  private static final Map<String, String> NO_CONFIGURATION_MAP = Map.of("NoConfigurationFile", "true");
  
  
  /**
   * Private constructor to prevent instantiation.
   */
  private ShortcutsUpdaterConfig() {}
  
  
  /**
   * Reads the configuration parameters from the configuration file, using the defaults when there is no configuration
   * file or it is unusable. Every caller loads this object once and reads the values from it, so that a process uses a
   * single snapshot of the configuration.
   *
   * @param appContext The application context to use for logging and warnings.
   *
   * @return The populated and validated parameters; never {@code null}.
   */
  static MoveWithShortcutsParams readConfiguredParams(@NotNull AAppContext appContext) {
  
    final File configFile = findConfigFile();
    
    MoveWithShortcutsParams result;
    
    if (configFile == null) {
    
      result = newParams(NO_CONFIGURATION_MAP, "Default values (no configuration file)", appContext);
    }
    else {
    
      try {
      
        final Map<String, String> configurationMap = toMap(readProperties(getCanonicalPath(configFile)));
        
        result = newParams(configurationMap
                         , "Configuration file " + dq(getCanonicalPathAsDescr(configFile)), appContext);
      }
      catch (RuntimeException e) {
      
        appContext.warnUser(NL + "Could not use the configuration file " + dq(getCanonicalPathAsDescr(configFile))
                                       + " : " + e.getLocalizedMessage() + NL2T + "Using the default values.");
                                       
        result = newParams(NO_CONFIGURATION_MAP, "Default values (unusable configuration file)", appContext);
      }
    }
    return result;
  }
  
  /**
   * Builds the configuration parameters from the given map.
   *
   * @param configurationMap The configuration map.<br>
   *
   * @param sourceDescr The description of the source of the values.<br>
   *
   * @param appContext The application context whose developer log receives the parameter diagnostics.
   *
   * @return The populated and validated parameters.
   */
  private static MoveWithShortcutsParams newParams(@NotNull Map<String, String> configurationMap
                                                 , @NotNull String              sourceDescr
                                                 , @NotNull AAppContext         appContext) {
                                                 
    final MoveWithShortcutsParams result = new MoveWithShortcutsParams(configurationMap
                                                                     , sourceDescr, appContext.devLog);
    result.populate();
    
    result.validate();
    
    return result;
  }
  
  /**
   * Tells whether the configuration file selects console mode, defaulting to {@code false} when there is no usable
   * configuration file. It runs before an application context exists, so it reads the property directly instead of
   * loading the parameters.
   *
   * @return Whether console mode is selected.
   */
  static boolean readConsole() {
  
    final File configFile = findConfigFile();
    
    boolean result = false;
    
    if (configFile != null) {
    
      try {
      
        final Map<String, String> configurationMap = toMap(readProperties(getCanonicalPath(configFile)));
        
        final String value = configurationMap.get(MoveWithShortcutsParams.CONSOLE_PARAM_NAME);
        
        if (value != null) {
        
          result = new BooleanStringParser().parse(value).booleanValue();
        }
      }
      catch (RuntimeException e) {
      
        result = false;
      }
    }
    return result;
  }
  
  /**
   * Finds the configuration file : next to the running JAR, or in the module resources when running from the IDE.
   *
   * @return The existing configuration file, or {@code null}.
   */
  private static File findConfigFile() {
  
    File result = null;
    
    final CodeSource codeSource = ShortcutsUpdaterConfig.class.getProtectionDomain().getCodeSource();
    
    if (codeSource != null) {
    
      final URL locationUrl = codeSource.getLocation();
      
      if (locationUrl != null) {
      
        try {
        
          final File location = new File(locationUrl.toURI());
          
          if (location.isDirectory()) {
          
            final URL resource = ShortcutsUpdaterConfig.class.getResource(SLASH + CONFIG_FILE_NAME);
            
            if (resource != null) {
            
              final File resourceFile = new File(resource.toURI());
              
              if (resourceFile.isFile()) {
              
                result = resourceFile;
              }
            }
            if (result == null) {
            
              final File projectFolder = location.getParentFile() == null ? null
                                                                          : location.getParentFile().getParentFile();
              if (projectFolder != null) {
              
                final File sourceFile = new File(
                                         projectFolder
                                        , calcPath("src", "main", "resources", CONFIG_FILE_NAME));
                if (sourceFile.isFile()) {
                
                  result = sourceFile;
                }
              }
            }
          }
          else {
          
            final File parentFolder = location.getParentFile();
            
            if (parentFolder != null) {
            
              final File externalFile = new File(parentFolder, CONFIG_FILE_NAME);
              
              if (externalFile.isFile()) {
              
                result = externalFile;
              }
            }
          }
        }
        catch (URISyntaxException e) {
          
          assertNull(result);
        }
      }
    }
    return result;
  }
  
}
