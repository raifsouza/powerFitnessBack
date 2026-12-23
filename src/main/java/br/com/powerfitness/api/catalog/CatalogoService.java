package br.com.powerfitness.api.catalog;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.powerfitness.api.inventory.Estoque;
import br.com.powerfitness.api.inventory.EstoqueRepository;
import jakarta.persistence.EntityManager;

@Service
public class CatalogoService {

    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;
    private final ProdutoVariacaoRepository variacaoRepository;
    private final EntityManager entityManager;
    private final EstoqueRepository estoqueRepository;

    public CatalogoService(
            EstoqueRepository estoqueRepository,
            CategoriaRepository categoriaRepository,
            ProdutoRepository produtoRepository,
            ProdutoVariacaoRepository variacaoRepository,
            EntityManager entityManager) {
        this.categoriaRepository = categoriaRepository;
        this.estoqueRepository = estoqueRepository;
        this.produtoRepository = produtoRepository;
        this.variacaoRepository = variacaoRepository;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listarCategoriasAtivas() {
        return categoriaRepository.findByAtivaTrueOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listarProdutos(
            Long categoriaId,
            String marca,
            String termo,
            String tamanho,
            String cor,
            BigDecimal precoMin,
            BigDecimal precoMax) {
        return produtoRepository.buscarCatalogo(categoriaId, marca, termo, tamanho, cor, precoMin, precoMax)
                .stream()
                .map(this::toProdutoResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscarPorSlug(String slug) {
        Produto produto = produtoRepository.findBySlugAndAtivoTrue(slug)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));
        return toProdutoResponse(produto);
    }

    @Transactional
    public ProdutoResponse criarProduto(ProdutoCriarRequest req) {
        if (produtoRepository.existsBySlug(req.slug().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Slug de produto já existe");
        }
        if (produtoRepository.existsBySkuBase(req.skuBase().trim())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU base já existe");
        }

        Categoria categoria = categoriaRepository.findById(req.categoriaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoria não encontrada"));

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome(req.nome().trim());
        produto.setSlug(req.slug().trim().toLowerCase());
        produto.setDescricao(req.descricao());
        produto.setMarca(req.marca().trim());
        produto.setSkuBase(req.skuBase().trim().toUpperCase());
        produto.setCodigoReferencia(req.codigoReferencia());
        produto.setPrecoVenda(req.precoVenda());
        produto.setPrecoPromocional(req.precoPromocional());
        produto.setAtivo(req.ativo() == null || req.ativo());
        produto.setDestaqueHome(Boolean.TRUE.equals(req.destaqueHome()));

        if (req.imagensUrls() != null) {
            for (int i = 0; i < req.imagensUrls().size(); i++) {
                ProdutoImagem img = new ProdutoImagem();
                img.setProduto(produto);
                img.setUrlImagem(req.imagensUrls().get(i));
                img.setTextoAlternativo(produto.getNome());
                img.setOrdem(i);
                img.setPrincipal(i == 0);
                produto.getImagens().add(img);
            }
        }

        Produto salvo = produtoRepository.save(produto);

        if (req.variacoes() != null) {
            for (VariacaoRequest vr : req.variacoes()) {
                adicionarVariacaoInterna(salvo, vr);
            }
        }

        return toProdutoResponse(salvo);
    }

    @Transactional
    public VariacaoResponse adicionarVariacao(Long produtoId, VariacaoRequest req) {
        Produto produto = produtoRepository.findById(produtoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado"));
        ProdutoVariacao variacao = adicionarVariacaoInterna(produto, req);
        return toVariacaoResponse(variacao);
    }

    private ProdutoVariacao adicionarVariacaoInterna(Produto produto, VariacaoRequest req) {
        String skuNormalizado = req.sku().trim().toUpperCase();
        if (variacaoRepository.existsBySkuIgnoreCase(skuNormalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU de variação já cadastrado: " + skuNormalizado);
        }

        ProdutoVariacao variacao = new ProdutoVariacao();
        variacao.setProduto(produto);
        variacao.setSku(skuNormalizado);
        variacao.setTamanho(req.tamanho());
        variacao.setCor(req.cor());
        variacao.setModelo(req.modelo());
        variacao.setNumeracao(req.numeracao());
        variacao.setPrecoAdicional(req.precoAdicional() != null ? req.precoAdicional() : BigDecimal.ZERO);
        variacao.setPrecoOverride(req.precoOverride());
        variacao.setPesoGramas(req.pesoGramas() != null ? req.pesoGramas() : 300);
        variacao.setAlturaCm(req.alturaCm() != null ? req.alturaCm() : 10);
        variacao.setLarguraCm(req.larguraCm() != null ? req.larguraCm() : 15);
        variacao.setComprimentoCm(req.comprimentoCm() != null ? req.comprimentoCm() : 20);
        variacao.setAtivo(req.ativo() == null || req.ativo());

        ProdutoVariacao salva = variacaoRepository.save(variacao);
        produto.getVariacoes().add(salva);

        // Inicializa o registro de estoque da variação na tabela `estoque`
        int saldoInicial = req.estoqueInicial() != null ? req.estoqueInicial() : 0;
        int estoqueMin = req.estoqueMinimo() != null ? req.estoqueMinimo() : 5;
        entityManager.createNativeQuery(
                "INSERT INTO estoque (variacao_id, saldo_disponivel, saldo_reservado, estoque_minimo) VALUES (?1, ?2, 0, ?3)")
                .setParameter(1, salva.getId())
                .setParameter(2, saldoInicial)
                .setParameter(3, estoqueMin)
                .executeUpdate();

        return salva;
    }

    private ProdutoResponse toProdutoResponse(Produto p) {
        List<String> urls = p.getImagens().stream().map(ProdutoImagem::getUrlImagem).toList();
        List<VariacaoResponse> vars = p.getVariacoes().stream().map(this::toVariacaoResponse).toList();
        return new ProdutoResponse(
                p.getId(),
                p.getCategoria() != null ? p.getCategoria().getId() : null,
                p.getCategoria() != null ? p.getCategoria().getNome() : null,
                p.getNome(),
                p.getSlug(),
                p.getDescricao(),
                p.getMarca(),
                p.getSkuBase(),
                p.getCodigoReferencia(),
                p.getPrecoVenda(),
                p.getPrecoPromocional(),
                p.isAtivo(),
                p.isDestaqueHome(),
                p.isCapaHome(),
                urls,
                vars);
    }

    private VariacaoResponse toVariacaoResponse(ProdutoVariacao v) {
        Estoque estoque = estoqueRepository.findByVariacaoId(v.getId()).orElse(null);
        Integer saldoDisponivel = estoque != null ? estoque.getSaldoDisponivel() : 0;
        Integer estoqueMinimo = estoque != null ? estoque.getEstoqueMinimo() : 0;

        return new VariacaoResponse(
                v.getId(),
                v.getSku(),
                v.getTamanho(),
                v.getCor(),
                v.getModelo(),
                v.getNumeracao(),
                v.getPrecoFinal(),
                saldoDisponivel,
                estoqueMinimo,
                v.isAtivo());
    }
}