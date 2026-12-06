package DistribuidoraAmaral.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@Entity
@Table(name = "entrega")
public class Entrega {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_entrega")
    private Integer idEntrega;

    @ManyToOne
    @JoinColumn(name = "id_pedido", nullable = false)
    private Pedido pedido;

    @ManyToOne
    @JoinColumn(name = "id_chofer", nullable = false)
    private Usuario chofer;

    @Column(name = "fecha_entrega")
    private LocalDate fechaEntrega;

    private String resultado;

    private String motivo;

    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;
}
