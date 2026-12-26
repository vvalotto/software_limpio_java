def log = new File(basedir, 'build.log').getText('UTF-8')
assert log.contains("El import 'java.util.List' sobra")
assert log.contains('(long_parameter_list)')
assert log.contains('ArchitectAnalyst sprint-1: 2 archivos')
assert new File(basedir, '.quality_control/architecture.jsonl').readLines().size() == 1

assert new File(basedir, 'codeguard-baseline.json').isFile()
assert new File(basedir, 'designreviewer-baseline.json').isFile()
assert log.count('hallazgos guardados en') == 2
assert log.count('que ya estaban en la línea de base') == 2
