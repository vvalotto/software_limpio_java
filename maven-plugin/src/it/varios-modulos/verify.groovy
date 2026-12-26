// Una sola corrida para los dos módulos.
def log = new File(basedir, 'build.log').getText('UTF-8')
assert log.count('DesignReviewer: 2 archivos') == 1
assert log.count('ArchitectAnalyst: 2 archivos') == 1
assert new File(basedir, '.quality_control/architecture.jsonl').isFile()

// Desde la línea de comandos y desde Maven se guarda la misma ruta.
assert new File(basedir, '.quality_control/architecture.jsonl').text.contains('"targets":[".."]')
