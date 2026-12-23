package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.inventory.Estoque;
import br.com.powerfitness.api.inventory.EstoqueRepository;

@Service
public class ProdutoAdminService {

    private static final Map<String, String> NUMERACAO_POR_TAMANHO = Map.of(
            "PP", "34,36",
            "P", "38,40",
            "M", "42,44",
            "G", "46,48",
            "GG", "50,52");

    private final ProdutoRepository produtoRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProdutoVariacaoRepository variacaoRepository;
    private final ProdutoImagemRepository produtoImagemRepository;
    private final EstoqueRepository estoqueRepository;

    public ProdutoAdminService(
            ProdutoRepository produtoRepository,
            CategoriaRepository categoriaRepository,
            ProdutoVariacaoRepository variacaoRepository,
            ProdutoImagemRepository produtoImagemRepository,
            EstoqueRepository estoqueRepository) {
        this.produtoRepository = produtoRepository;
        this.categoriaRepository = categoriaRepository;
        this.variacaoRepository = variacaoRepository;
        this.produtoImagemRepository = produtoImagemRepository;
        this.estoqueRepository = estoqueRepository;
    }

    @Transactional
    public ProdutoResponse criarProduto(ProdutoCadastroRequest req) {
        Categoria categoria = resolverCategoria(req);

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome(req.nome().trim());
        produto.setSlug(gerarSlug(req.slug() != null && !req.slug().isBlank() ? req.slug() : req.nome()));
        produto.setDescricao(req.descricao() != null ? req.descricao().trim() : "");
        produto.setMarca(req.marca().trim());
        produto.setSkuBase(req.skuBase().trim().toUpperCase(Locale.ROOT));
        produto.setCodigoReferencia(
                req.codigoReferencia() != null && !req.codigoReferencia().isBlank()
                        ? req.codigoReferencia().trim()
                        : null);
        produto.setPrecoVenda(req.precoVenda());
        produto.setPrecoPromocional(req.precoPromocional());
        produto.setAtivo(req.ativo() == null || req.ativo());
        produto.setDestaqueHome(Boolean.TRUE.equals(req.destaqueHome()));

        Produto produtoSalvo = produtoRepository.save(produto);

        List<ProdutoImagem> imagensSalvas = salvarImagens(produtoSalvo, req.imagens());

        for (ProdutoCadastroRequest.VariacaoCadastroItem item : req.variacoes()) {
            String skuNormalizado = item.sku().trim().toUpperCase(Locale.ROOT);
            if (variacaoRepository.existsBySkuIgnoreCase(skuNormalizado)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Já existe variação com o SKU: " + skuNormalizado);
            }

            String tamanhoLimpo = vazioParaNull(item.tamanho());
            if (tamanhoLimpo != null) {
                tamanhoLimpo = tamanhoLimpo.toUpperCase(Locale.ROOT);
            }
            String numeracaoLimpa = vazioParaNull(item.numeracao());
            if (numeracaoLimpa == null && tamanhoLimpo != null) {
                numeracaoLimpa = NUMERACAO_POR_TAMANHO.get(tamanhoLimpo);
            }

            ProdutoVariacao variacao = new ProdutoVariacao();
            variacao.setProduto(produtoSalvo);
            variacao.setSku(skuNormalizado);
            variacao.setCor(item.cor().trim());
            variacao.setTamanho(tamanhoLimpo);
            variacao.setNumeracao(numeracaoLimpa);
            variacao.setModelo(vazioParaNull(item.modelo()));
            variacao.setPrecoAdicional(item.precoAdicional() != null ? item.precoAdicional() : BigDecimal.ZERO);
            variacao.setPrecoOverride(item.precoOverride());
            variacao.setPesoGramas(item.pesoGramas() != null ? item.pesoGramas() : 300);
            variacao.setAlturaCm(item.alturaCm() != null ? item.alturaCm() : 10);
            variacao.setLarguraCm(item.larguraCm() != null ? item.larguraCm() : 15);
            variacao.setComprimentoCm(item.comprimentoCm() != null ? item.comprimentoCm() : 20);
            variacao.setAtivo(item.ativo() == null || item.ativo());

            ProdutoVariacao variacaoSalva = variacaoRepository.save(variacao);

            Estoque estoque = new Estoque();
            estoque.setVariacao(variacaoSalva);
            estoque.setSaldoDisponivel(Math.max(0, item.estoqueInicial() != null ? item.estoqueInicial() : 0));
            estoque.setSaldoReservado(0);
            estoque.setEstoqueMinimo(Math.max(0, item.estoqueMinimo() != null ? item.estoqueMinimo() : 5));
            estoqueRepository.save(estoque);
        }

        List<ProdutoVariacao> variacoesSalvas = variacaoRepository.findByProdutoId(produtoSalvo.getId());
        List<String> imagensUrls = imagensSalvas.stream()
                .map(ProdutoImagem::getUrlImagem)
                .toList();

        return toResponse(produtoSalvo, variacoesSalvas, imagensUrls);
    }

    @Transactional
    public ProdutoResponse atualizarParcial(Long id, ProdutoAtualizacaoRequest req) {
        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));

        if (req.nome() != null && !req.nome().isBlank()) {
            produto.setNome(req.nome().trim());
        }
        if (req.descricao() != null) {
            produto.setDescricao(req.descricao().trim());
        }
        if (req.marca() != null && !req.marca().isBlank()) {
            produto.setMarca(req.marca().trim());
        }
        if (req.precoVenda() != null) {
            produto.setPrecoVenda(req.precoVenda());
        }
        if (req.precoPromocional() != null) {
            produto.setPrecoPromocional(req.precoPromocional());
        }
        if (req.ativo() != null) {
            produto.setAtivo(req.ativo());
        }
        if (req.destaqueHome() != null) {
            produto.setDestaqueHome(req.destaqueHome());
        }

        if (Boolean.TRUE.equals(req.capaHome())) {
            produtoRepository.limparCapaHomeExceto(produto.getId());
            produto.setCapaHome(true);
            produto.setDestaqueHome(true);
        } else if (Boolean.FALSE.equals(req.capaHome())) {
            produto.setCapaHome(false);
        }

        Produto atualizado = produtoRepository.saveAndFlush(produto);
        List<ProdutoVariacao> variacoes = variacaoRepository.findByProdutoId(atualizado.getId());
        List<String> imagensUrls = produtoImagemRepository
                .findByProdutoIdOrderByOrdemAscIdAsc(atualizado.getId())
                .stream()
                .map(ProdutoImagem::getUrlImagem)
                .toList();

        return toResponse(atualizado, variacoes, imagensUrls);
    }

    private List<ProdutoImagem> salvarImagens(Produto produto, List<String> imagensReq) {
        if (imagensReq == null || imagensReq.isEmpty()) {
            return List.of();
        }
        List<ProdutoImagem> salvas = new ArrayList<>();
        int ordem = 0;
        String altTexto = produto.getNome() != null ? produto.getNome().trim() : "";
        for (String urlRaw : imagensReq) {
            if (urlRaw == null || urlRaw.isBlank()) {
                continue;
            }
            ProdutoImagem img = new ProdutoImagem();
            img.setProduto(produto);
            img.setUrlImagem(urlRaw.trim());
            img.setTextoAlternativo(altTexto);
            img.setOrdem(ordem);
            img.setPrincipal(ordem == 0);
            salvas.add(produtoImagemRepository.save(img));
            ordem++;
        }
        return salvas;
    }

    private Categoria resolverCategoria(ProdutoCadastroRequest req) {
        if (req.categoriaId() != null) {
            return categoriaRepository.findById(req.categoriaId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Categoria não encontrada para o ID: " + req.categoriaId()));
        }
        if (req.categoriaNome() != null && !req.categoriaNome().isBlank()) {
            return categoriaRepository.findByNomeIgnoreCase(req.categoriaNome().trim())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Categoria não encontrada: " + req.categoriaNome()));
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a categoria do produto");
    }

    private String gerarSlug(String texto) {
        String semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return semAcento
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
    }

    private String vazioParaNull(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
    }

    private ProdutoResponse toResponse(
            Produto produto,
            List<ProdutoVariacao> variacoes,
            List<String> imagensUrls) {
        List<VariacaoResponse> variacoesResponse = variacoes.stream()
                .map(v -> new VariacaoResponse(
                        v.getId(),
                        v.getSku(),
                        v.getTamanho(),
                        v.getCor(),
                        v.getModelo(),
                        v.getNumeracao(),
                        v.getPrecoFinal(),
                        buscarEstoqueDisponivel(v.getId()),
                        buscarEstoqueMinimo(v.getId()),
                        v.isAtivo()))
                .toList();

        return new ProdutoResponse(
                produto.getId(),
                produto.getCategoria() != null ? produto.getCategoria().getId() : null,
                produto.getCategoria() != null ? produto.getCategoria().getNome() : null,
                produto.getNome(),
                produto.getSlug(),
                produto.getDescricao(),
                produto.getMarca(),
                produto.getSkuBase(),
                produto.getCodigoReferencia(),
                produto.getPrecoVenda(),
                produto.getPrecoPromocional(),
                produto.isAtivo(),
                produto.isDestaqueHome(),
                produto.isCapaHome(),
                imagensUrls,
                variacoesResponse);
    }

    private int buscarEstoqueDisponivel(Long variacaoId) {
        return estoqueRepository.findByVariacaoId(variacaoId)
                .map(Estoque::getSaldoDisponivel)
                .orElse(0);
    }

    private Integer buscarEstoqueMinimo(Long variacaoId) {
        return estoqueRepository.findByVariacaoId(variacaoId)
                .map(Estoque::getEstoqueMinimo) // ajuste para o getter real
                .orElse(0);
    }
}