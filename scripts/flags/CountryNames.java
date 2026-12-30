import java.util.Locale;

/**
 * Prints the name of each country code given, in the app's ten languages, from the CLDR data that
 * comes with the JDK: one line per country, the code then the ten names, separated by tabs.
 *
 *     java scripts/flags/CountryNames.java BR PT ...
 */
public class CountryNames {
    public static void main(String[] codes) {
        String[] languages = {"en", "pt-BR", "es", "fr", "it", "de", "ru", "ja", "zh-CN", "ar"};
        for (String code : codes) {
            StringBuilder line = new StringBuilder(code);
            Locale country = new Locale.Builder().setRegion(code).build();
            for (String language : languages) {
                line.append('\t').append(country.getDisplayCountry(Locale.forLanguageTag(language)));
            }
            System.out.println(line);
        }
    }
}
