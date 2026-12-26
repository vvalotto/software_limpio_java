def log = new File(basedir, 'build.log').getText('UTF-8')
assert log.contains('BLOQUEADO: hay hallazgos críticos nuevos.')
assert log.contains('DesignReviewer encontró críticos nuevos')
