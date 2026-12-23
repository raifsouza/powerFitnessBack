package br.com.powerfitness.api.customer;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.auth.Usuario;
import br.com.powerfitness.api.auth.UsuarioRepository;
import br.com.powerfitness.api.common.util.CpfValidator;

@Service
public class ClienteService {

    private final UsuarioRepository usuarioRepository;
    private final ClienteRepository clienteRepository;
    private final EnderecoRepository enderecoRepository;
    private final PasswordEncoder passwordEncoder;

    public ClienteService(
            UsuarioRepository usuarioRepository,
            ClienteRepository clienteRepository,
            EnderecoRepository enderecoRepository,
            PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.clienteRepository = clienteRepository;
        this.enderecoRepository = enderecoRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ClienteResponse cadastrar(ClienteCadastroRequest req) {
        if (!req.senha().equals(req.confirmacaoSenha())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Senha e confirmação de senha não conferem");
        }

        String cpfLimpo = CpfValidator.sanitize(req.cpf());
        if (!CpfValidator.isValid(cpfLimpo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "CPF inválido");
        }

        String emailNormalizado = req.email().trim().toLowerCase();
        if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        }

        if (clienteRepository.existsByCpf(cpfLimpo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CPF já cadastrado");
        }

        Usuario usuario = new Usuario();
        usuario.setEmail(emailNormalizado);
        usuario.setSenhaHash(passwordEncoder.encode(req.senha()));
        usuario.setTipoUsuario("CLIENTE");
        usuario.setAtivo(true);
        usuario.setBloqueado(false);
        Usuario usuarioSalvo = usuarioRepository.save(usuario);

        Cliente cliente = new Cliente();
        cliente.setUsuario(usuarioSalvo);
        cliente.setNomeCompleto(req.nomeCompleto().trim());
        cliente.setCpf(cpfLimpo);
        cliente.setTelefone(req.telefone().trim());
        cliente.setDataNascimento(req.dataNascimento());
        cliente.setConsentimentoLgpd(Boolean.TRUE.equals(req.consentimentoLgpd()));
        Cliente salvo = clienteRepository.save(cliente);

        return toClienteResponse(salvo);
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscarPerfilPorEmail(String email) {
        Cliente cliente = clienteRepository.findByUsuarioEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));
        return toClienteResponse(cliente);
    }

    @Transactional(readOnly = true)
    public List<EnderecoResponse> listarEnderecos(String email) {
        Cliente cliente = buscarEntidadePorEmail(email);
        return enderecoRepository.findByClienteIdAndAtivoTrueOrderByPrincipalDescIdAsc(cliente.getId())
                .stream()
                .map(this::toEnderecoResponse)
                .toList();
    }

    @Transactional
    public EnderecoResponse adicionarEndereco(String email, EnderecoRequest req) {
        Cliente cliente = buscarEntidadePorEmail(email);
        long totalAtivos = enderecoRepository.countByClienteIdAndAtivoTrue(cliente.getId());

        boolean tornarPrincipal = req.principal() || totalAtivos == 0;
        if (tornarPrincipal) {
            enderecoRepository.limparEnderecosPrincipais(cliente.getId());
        }

        Endereco endereco = new Endereco();
        endereco.setCliente(cliente);
        preencherCamposEndereco(endereco, req);
        endereco.setPrincipal(tornarPrincipal);
        endereco.setAtivo(true);

        return toEnderecoResponse(enderecoRepository.save(endereco));
    }

    @Transactional
    public EnderecoResponse definirPrincipal(String email, Long enderecoId) {
        Cliente cliente = buscarEntidadePorEmail(email);
        Endereco endereco = enderecoRepository.findByIdAndClienteIdAndAtivoTrue(enderecoId, cliente.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Endereço não encontrado"));

        enderecoRepository.limparEnderecosPrincipais(cliente.getId());
        endereco.setPrincipal(true);
        return toEnderecoResponse(enderecoRepository.save(endereco));
    }

    private Cliente buscarEntidadePorEmail(String email) {
        return clienteRepository.findByUsuarioEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));
    }

    private void preencherCamposEndereco(Endereco e, EnderecoRequest req) {
        e.setIdentificacao(req.identificacao().trim());
        e.setCep(req.cep().replaceAll("\\D", ""));
        e.setLogradouro(req.logradouro().trim());
        e.setNumero(req.numero().trim());
        e.setComplemento(req.complemento() != null ? req.complemento().trim() : null);
        e.setBairro(req.bairro().trim());
        e.setCidade(req.cidade().trim());
        e.setEstado(req.estado().trim().toUpperCase());
    }

    private ClienteResponse toClienteResponse(Cliente c) {
        return new ClienteResponse(
                c.getId(),
                c.getUsuario().getEmail(),
                c.getNomeCompleto(),
                c.getCpf(),
                c.getTelefone(),
                c.getDataNascimento());
    }

    private EnderecoResponse toEnderecoResponse(Endereco e) {
        return new EnderecoResponse(
                e.getId(),
                e.getIdentificacao(),
                e.getCep(),
                e.getLogradouro(),
                e.getNumero(),
                e.getComplemento(),
                e.getBairro(),
                e.getCidade(),
                e.getEstado(),
                e.isPrincipal());
    }
}