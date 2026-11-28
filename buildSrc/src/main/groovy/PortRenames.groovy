import org.gradle.api.GradleException

import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * The rename table of gradle/renames/*.tsv: two tab-separated columns (newer name, older name), applied in file order
 * to each line. Rows are literal text; one that starts or ends with an identifier character matches only at a word
 * boundary there, so {@code GuiGraphicsExtractor} does not touch {@code GuiGraphicsExtractorInvoker}.
 */
class PortRenames implements Serializable {
    private final List<String> from = []
    private final List<String> to = []
    private final List<Pattern> patterns = []

    static PortRenames load(File table) {
        def renames = new PortRenames()
        table.eachLine('UTF-8') { String line ->
            if (line.isBlank() || line.startsWith('#')) {
                return
            }
            def cols = line.split('\t', -1)
            if (cols.length != 2 || cols[0].isEmpty()) {
                throw new GradleException("${table}: not two tab-separated columns: ${line}")
            }
            def ident = ~/[A-Za-z0-9_]/
            def head = cols[0].substring(0, 1) ==~ ident ? '(?<![A-Za-z0-9_])' : ''
            def tail = cols[0].substring(cols[0].length() - 1) ==~ ident ? '(?![A-Za-z0-9_])' : ''
            renames.from << cols[0]
            renames.to << cols[1]
            renames.patterns << Pattern.compile(head + Pattern.quote(cols[0]) + tail)
        }
        renames
    }

    String apply(String line, int[] hits = null) {
        for (int i = 0; i < patterns.size(); i++) {
            Matcher m = patterns[i].matcher(line)
            if (m.find()) {
                if (hits != null) {
                    hits[i]++
                }
                line = m.replaceAll(Matcher.quoteReplacement(to[i]))
            }
        }
        line
    }

    /** Fails on a row that renames nothing in {@code dirs}: the newer name it was written for is gone. */
    void check(File table, Collection<File> dirs) {
        int[] hits = new int[patterns.size()]
        int files = 0
        int lines = 0
        dirs.findAll { it.isDirectory() }.each { dir ->
            dir.eachFileRecurse { File f ->
                if (!f.name.endsWith('.java')) {
                    return
                }
                int changed = 0
                f.eachLine('UTF-8') { String line ->
                    if (apply(line, hits) != line) {
                        changed++
                    }
                }
                if (changed > 0) {
                    files++
                    lines += changed
                }
            }
        }
        def stale = (0..<hits.length).findAll { hits[it] == 0 }.collect { from[it] }
        if (stale) {
            throw new GradleException("${table}: rows that match nothing in ${dirs*.path}: ${stale}")
        }
        println "port renames: ${patterns.size()} rows, ${lines} lines in ${files} files"
    }
}
