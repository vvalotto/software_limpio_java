def log = new File(basedir, 'build.log').getText('UTF-8')
assert log.contains('mvn verify softwarelimpio:designreviewer')
