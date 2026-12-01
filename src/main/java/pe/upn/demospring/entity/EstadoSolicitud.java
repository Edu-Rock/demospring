package pe.upn.demospring.entity;

/** Estado de una solicitud de inscripcion en linea. */
public enum EstadoSolicitud {
    PENDIENTE,
    APROBADA,
    RECHAZADA,
    /** El cliente la retiro antes de que la revisaran. */
    RETIRADA
}