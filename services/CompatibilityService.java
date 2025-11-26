package com.exemplo.services;

import com.exemplo.models.Peca;
import com.exemplo.models.VendaItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.json.JSONObject;


/**
 * Serviço responsável por verificar a compatibilidade entre as peças de um computador.
 */
public class CompatibilityService {
    private final SupabaseService supabaseService = new SupabaseService();

    /**
     * Verifica a compatibilidade de uma lista de itens do carrinho.
     * @param itens A lista de VendaItem do carrinho.
     * @return Uma lista de strings contendo mensagens de sucesso, alerta ou erro.
     */
    public List<String> verificarCompatibilidade(List<VendaItem> itens) {
        List<String> resultados = new ArrayList<>();
        if (itens.size() < 2) {
            resultados.add("INFO: Adicione pelo menos duas peças para verificar a compatibilidade.");
            return resultados;
        }

        // Encontra as peças chave no carrinho
        Optional<Peca> placaMaeOpt = encontrarPecaPorTipo(itens, "PlacaMae");
        Optional<Peca> processadorOpt = encontrarPecaPorTipo(itens, "Processador");
        Optional<Peca> ramOpt = encontrarPecaPorTipo(itens, "Ram");
        Optional<Peca> fonteOpt = encontrarPecaPorTipo(itens, "FonteDeAlimentacao");

        // (Você pode adicionar mais peças como PlacaDeVideo e Fonte aqui)

        // ===== INÍCIO DA SÉRIE DE VERIFICAÇÕES (IFs) =====

        // 1. Compatibilidade entre Placa-Mãe e Processador (CPU)
        if (placaMaeOpt.isPresent() && processadorOpt.isPresent()) {
            Peca placaMae = placaMaeOpt.get();
            Peca processador = processadorOpt.get();

            try {
                // Buscar dados no Supabase
                JSONObject placaMaeDB = supabaseService.buscarDadosPeca(placaMae.getPecaId(), "placa_mae");
                JSONObject cpuDB = supabaseService.buscarDadosPeca(processador.getPecaId(), "processador");

                if (placaMaeDB == null || cpuDB == null) {
                    resultados.add("AVISO: Não foi possível encontrar dados da Placa-Mãe ou Processador no banco.");
                    return resultados;
                }

                // PUXA os campos reais da tabela
                String socketPlacaMae = placaMaeDB.optString("socket_placa_mae", null);
                String socketProcessador = cpuDB.optString("socket_processador", null);

                System.out.println("SOCKET_PLACA_MAE (DB) = " + socketPlacaMae);
                System.out.println("SOCKET_PROCESSADOR (DB) = " + socketProcessador);

                if (socketPlacaMae != null && socketProcessador != null) {
                    if (socketPlacaMae.equalsIgnoreCase(socketProcessador)) {
                        resultados.add("SUCESSO: O Processador é compatível com o socket da Placa-Mãe (" + socketPlacaMae + ").");
                    } else {
                        resultados.add("ERRO: O Processador (" + socketProcessador
                                + ") é INCOMPATÍVEL com o socket da Placa-Mãe (" + socketPlacaMae + ").");
                    }
                } else {
                    resultados.add("AVISO: Dados de socket ausentes — verifique as tabelas do banco.");
                }

            } catch (Exception e) {
                resultados.add("ERRO: Falha ao consultar Supabase (CPU ↔ Placa-Mãe): " + e.getMessage());
                e.printStackTrace();
            }
        }


        // 2. Compatibilidade entre Placa-Mãe e Memória RAM
        if (placaMaeOpt.isPresent() && ramOpt.isPresent()) {

            Peca placaMae = placaMaeOpt.get();
            Peca ram = ramOpt.get();

            try {
                // Buscar dados reais no banco
                JSONObject placaMaeDB = supabaseService.buscarDadosPeca(placaMae.getPecaId(), "placa_mae");
                JSONObject ramDB = supabaseService.buscarDadosPeca(ram.getPecaId(), "ram");

                if (placaMaeDB == null || ramDB == null) {
                    resultados.add("AVISO: Dados da placa-mãe ou da RAM não encontrados no banco.");
                    return resultados;
                }

                // Campos reais do banco
                String tipoRamPlacaMae = placaMaeDB.optString("tipo_ram_suportado", null);
                String tipoRamMemoria = ramDB.optString("tipo_ram", null);

                System.out.println("TIPO_RAM_SUPORTADO (DB) = " + tipoRamPlacaMae);
                System.out.println("TIPO_RAM (DB) = " + tipoRamMemoria);

                if (tipoRamPlacaMae != null && tipoRamMemoria != null) {
                    if (tipoRamPlacaMae.equalsIgnoreCase(tipoRamMemoria)) {
                        resultados.add("SUCESSO: A Memória RAM (" + tipoRamMemoria + ") é compatível com a Placa-Mãe.");
                    } else {
                        resultados.add("ERRO: A Memória RAM (" + tipoRamMemoria
                                + ") é INCOMPATÍVEL com o tipo suportado pela Placa-Mãe (" + tipoRamPlacaMae + ").");
                    }
                } else {
                    resultados.add("AVISO: Não foi possível verificar a compatibilidade de RAM porque os dados estão incompletos.");
                }

            } catch (Exception e) {
                resultados.add("ERRO: Falha ao consultar Supabase: " + e.getMessage());
                e.printStackTrace();
            }
        }

        // 3. Compatibilidade Processador × Fonte de Alimentação
        if (processadorOpt.isPresent() && fonteOpt.isPresent()) {

            Peca processador = processadorOpt.get();
            Peca fonte = fonteOpt.get();

            try {
                // Buscar dados reais no banco
                JSONObject processadorDB = supabaseService.buscarDadosPeca(processador.getPecaId(), "processador");
                JSONObject fonteDB = supabaseService.buscarDadosPeca(fonte.getPecaId(), "fonte_de_alimentacao");

                if (processadorDB == null || fonteDB == null) {
                    resultados.add("AVISO: Dados do processador ou da fonte não encontrados no banco.");
                } else {

                    // Campos reais
                    int consumoCPU = processadorDB.optInt("gasto_energetico_w", -1);
                    int capacidadeFonte = fonteDB.optInt("capacidade_w", -1);
                    String selo = fonteDB.optString("selo_eficiencia", "desconhecido");

                    System.out.println("CPU TDP = " + consumoCPU);
                    System.out.println("FONTE W = " + capacidadeFonte);
                    System.out.println("SELO = " + selo);

                    if (consumoCPU > 0 && capacidadeFonte > 0) {
                        if (capacidadeFonte >= (consumoCPU + 100)) {
                            resultados.add("SUCESSO: A fonte possui potência suficiente ("
                                    + capacidadeFonte + "W). Isso suporta apenas o processador. "
                                    + "Considere verificar também os requisitos da placa de vídeo, caso vá utilizá-la.");

                        } else {
                            resultados.add("ERRO: A fonte (" + capacidadeFonte +
                                    "W) pode não suportar o consumo do processador (" + consumoCPU + "W).");
                        }
                    } else {
                        resultados.add("AVISO: Dados de potência da fonte ou consumo do processador incompletos.");
                    }
                }

            } catch (Exception e) {
                resultados.add("ERRO: Falha ao consultar Supabase (CPU ↔ Fonte): " + e.getMessage());
                e.printStackTrace();
            }
        }

        // 4. Compatibilidade RAM × Fonte de Alimentação
        if (ramOpt.isPresent() && fonteOpt.isPresent()) {

            Peca ram = ramOpt.get();
            Peca fonte = fonteOpt.get();

            try {
                JSONObject fonteDB = supabaseService.buscarDadosPeca(fonte.getPecaId(), "fonte_de_alimentacao");

                if (fonteDB == null) {
                    resultados.add("AVISO: Não foi possível buscar dados da Fonte no banco.");
                } else {
                    int capacidadeFonte = fonteDB.optInt("capacidade_w", -1);

                    if (capacidadeFonte > 0) {
                        resultados.add(
                                "INFO: A memória RAM não possui consumo energético relevante. " +
                                        "Se a fonte suporta o processador, ela suportará a RAM sem problemas. " +
                                        "Potência da fonte: " + capacidadeFonte + "W."
                        );
                    } else {
                        resultados.add("AVISO: Não foi possível verificar a potência da fonte para confirmar a compatibilidade com a RAM.");
                    }
                }

            } catch (Exception e) {
                resultados.add("ERRO: Falha ao consultar Supabase (RAM ↔ Fonte): " + e.getMessage());
                e.printStackTrace();
            }
        }

        // 5. Compatibilidade Placa de Vídeo × Fonte (com ou sem processador)
        Optional<Peca> gpuOpt = encontrarPecaPorTipo(itens, "PlacaDeVideo");

        if (gpuOpt.isPresent() && fonteOpt.isPresent()) {

            Peca gpu = gpuOpt.get();
            Peca fonte = fonteOpt.get();

            // Verifica se existe processador no carrinho
            Optional<Peca> processadorOpt2 = encontrarPecaPorTipo(itens, "Processador");

            try {
                // Dados da GPU e Fonte
                JSONObject gpuDB = supabaseService.buscarDadosPeca(gpu.getPecaId(), "placa_de_video");
                JSONObject fonteDB = supabaseService.buscarDadosPeca(fonte.getPecaId(), "fonte_de_alimentacao");

                if (gpuDB == null || fonteDB == null) {
                    resultados.add("AVISO: Dados da GPU ou da Fonte não encontrados no banco.");
                    return resultados;
                }

                int consumoGPU = gpuDB.optInt("gasto_energetico_w", -1);
                int capacidadeFonte = fonteDB.optInt("capacidade_w", -1);

                int consumoCPU = 0;
                boolean temProcessador = false;

                // Se tiver CPU, buscamos o consumo e somamos
                if (processadorOpt2.isPresent()) {
                    temProcessador = true;
                    Peca cpu = processadorOpt2.get();

                    JSONObject cpuDB = supabaseService.buscarDadosPeca(cpu.getPecaId(), "processador");

                    if (cpuDB != null) {
                        consumoCPU = cpuDB.optInt("gasto_energetico_w", 0);
                    }
                }

                int consumoTotal = consumoGPU + consumoCPU;

                System.out.println("GPU TDP = " + consumoGPU);
                System.out.println("CPU TDP = " + consumoCPU + " (somado? " + temProcessador + ")");
                System.out.println("Consum TOTAL = " + consumoTotal);
                System.out.println("FONTE W = " + capacidadeFonte);

                if (consumoGPU <= 0 || capacidadeFonte <= 0) {
                    resultados.add("AVISO: Dados incompletos para verificar compatibilidade com a fonte.");
                    return resultados;
                }

                // margem 20%
                int margemRecomendada = (int) (consumoTotal * 1.2);

                if (capacidadeFonte >= margemRecomendada) {
                    if (temProcessador) {
                        resultados.add("SUCESSO: A fonte suporta a GPU + CPU com margem de segurança.");
                    } else {
                        resultados.add("SUCESSO: A fonte suporta a GPU, mas lembre-se de incluir o consumo do processador.");
                    }
                } else {
                    if (temProcessador) {
                        resultados.add("ERRO: A fonte (" + capacidadeFonte + "W) é insuficiente para GPU + CPU "
                                + "(" + consumoTotal + "W). Recomendado pelo menos " + margemRecomendada + "W.");
                    } else {
                        resultados.add("ERRO: A fonte (" + capacidadeFonte + "W) pode ser insuficiente para a GPU "
                                + "(" + consumoGPU + "W). Considere também o TDP do processador.");
                    }
                }

            } catch (Exception e) {
                resultados.add("ERRO: Falha ao consultar Supabase (GPU ↔ Fonte): " + e.getMessage());
                e.printStackTrace();
            }
        }

        // 6. Compatibilidade Placa-Mãe × Placa de Vídeo (PCI Express)
        if (placaMaeOpt.isPresent() && itens.stream().anyMatch(i ->
                "PlacaDeVideo".equalsIgnoreCase(i.getPeca().getTipoPeca()))) {

            Peca placaMae = placaMaeOpt.get();
            Peca placaVideo = itens.stream()
                    .map(VendaItem::getPeca)
                    .filter(p -> "PlacaDeVideo".equalsIgnoreCase(p.getTipoPeca()))
                    .findFirst()
                    .orElse(null);

            if (placaVideo != null) {
                try {
                    // Buscar dados reais no Supabase
                    JSONObject placaMaeDB = supabaseService.buscarDadosPeca(placaMae.getPecaId(), "placa_mae");
                    JSONObject gpuDB = supabaseService.buscarDadosPeca(placaVideo.getPecaId(), "placa_de_video");

                    if (placaMaeDB == null || gpuDB == null) {
                        resultados.add("AVISO: Dados da placa-mãe ou da placa de vídeo não encontrados no banco.");
                        return resultados;
                    }

                    String pciSuportado = placaMaeDB.optString("versao_pci_principal", null);
                    String pciNecessario = gpuDB.optString("interface_pci_necessaria", null);

                    System.out.println("PCI_SUPORTADO_MAE = " + pciSuportado);
                    System.out.println("PCI_NECESSARIO_GPU = " + pciNecessario);

                    if (pciSuportado == null || pciNecessario == null) {
                        resultados.add("AVISO: Não foi possível verificar o barramento PCI Express (dados incompletos).");
                    } else {
                        if (pciSuportado.toLowerCase().contains("x16")
                                && pciNecessario.toLowerCase().contains("x16")) {

                            resultados.add("SUCESSO: A Placa-Mãe suporta o barramento PCIe necessário pela Placa de Vídeo ("
                                    + pciNecessario + ").");
                        } else {
                            resultados.add("ERRO: A interface PCIe da Placa de Vídeo (" + pciNecessario
                                    + ") não é compatível com a interface suportada pela Placa-Mãe ("
                                    + pciSuportado + ").");
                        }
                    }

                } catch (Exception e) {
                    resultados.add("ERRO: Falha ao consultar Supabase para compatibilidade PCIe: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }



        // (Você pode adicionar mais regras aqui, como PCI Express, consumo de energia, etc.)

        if (resultados.isEmpty()) {
            resultados.add("INFO: Nenhuma regra de compatibilidade pôde ser aplicada às peças selecionadas.");
        }

        return resultados;
    }

    /**
     * Helper para encontrar uma peça de um tipo específico na lista de itens.
     */
    private Optional<Peca> encontrarPecaPorTipo(List<VendaItem> itens, String tipoPeca) {
        return itens.stream()
                .map(VendaItem::getPeca)
                .filter(peca -> tipoPeca.equalsIgnoreCase(peca.getTipoPeca()))
                .findFirst();
    }
}
