package plugin.ap.dialogAuth.init;

import io.papermc.paper.plugin.loader.PluginClasspathBuilder;
import io.papermc.paper.plugin.loader.PluginLoader;
import io.papermc.paper.plugin.loader.library.impl.MavenLibraryResolver;
import org.eclipse.aether.artifact.DefaultArtifact;
import org.eclipse.aether.graph.Dependency;
import org.eclipse.aether.repository.RemoteRepository;

public class LibraryLoader implements PluginLoader {
    @Override
    public void classloader(PluginClasspathBuilder classpathBuilder) {
        MavenLibraryResolver resolver = new MavenLibraryResolver();
        resolver.addRepository(new RemoteRepository.Builder("central", "default", MavenLibraryResolver.MAVEN_CENTRAL_DEFAULT_MIRROR).build());
        resolver.addDependency(new Dependency(new DefaultArtifact("com.zaxxer", "HikariCP", "jar", "5.0.1"), null));
        resolver.addDependency(new Dependency(new DefaultArtifact("org.xerial", "sqlite-jdbc", "jar", "3.50.3.0"), null));
        resolver.addDependency(new Dependency(new DefaultArtifact("org.mindrot", "jbcrypt", "jar", "0.4"), null));

        classpathBuilder.addLibrary(resolver);
    }
}
