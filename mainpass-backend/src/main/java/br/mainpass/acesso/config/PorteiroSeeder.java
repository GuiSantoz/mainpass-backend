package br.mainpass.acesso.config;

import br.mainpass.acesso.usuario.Perfil;
import br.mainpass.acesso.usuario.Usuario;
import br.mainpass.acesso.usuario.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("dev")
@ConditionalOnProperty(name = "mainpass.seed.porteiro.enabled", havingValue = "true")
public class PorteiroSeeder implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(PorteiroSeeder.class);
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final String email, cpf, senha, nome, telefone;

    public PorteiroSeeder(UsuarioRepository usuarios, PasswordEncoder encoder,
                          @Value("${mainpass.seed.porteiro.email}") String email,
                          @Value("${mainpass.seed.porteiro.cpf}") String cpf,
                          @Value("${mainpass.seed.porteiro.senha}") String senha,
                          @Value("${mainpass.seed.porteiro.nome}") String nome,
                          @Value("${mainpass.seed.porteiro.telefone}") String telefone) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.cpf = cpf.replaceAll("\\D", "");
        this.senha = senha;
        this.nome = nome.trim();
        this.telefone = telefone.replaceAll("\\D", "");
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length() > 160
                || cpf.length() != 11 || nome.isBlank() || nome.length() > 120
                || (!telefone.isEmpty() && !telefone.matches("[0-9]{10,11}"))
                || senha.length() < 12 || senha.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Configure dados validos e senha forte para o porteiro de desenvolvimento.");
        }
        var existente = usuarios.findByEmail(email);
        if (existente.isPresent()) {
            if (existente.get().getPerfil() != Perfil.OPERADOR) {
                throw new IllegalStateException("E-mail ja pertence a outro perfil; seed nao altera privilegios.");
            }
            log.info("Conta de portaria existente preservada.");
            return;
        }
        if (usuarios.existsByCpf(cpf)) throw new IllegalStateException("CPF ja cadastrado.");
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setCpf(cpf);
        usuario.setTelefone(telefone.isEmpty() ? null : telefone);
        usuario.setSenhaHash(encoder.encode(senha));
        usuario.setPerfil(Perfil.OPERADOR);
        usuario.setAtivo(true);
        usuarios.saveAndFlush(usuario);
        log.info("Conta de portaria criada para desenvolvimento.");
    }
}
