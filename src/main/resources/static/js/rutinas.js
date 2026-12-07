// Función para hacer un preview de una imagen antes de subirla
function mostrarImagen(input) {
    if (input.files && input.files[0]) {
        const imagen = input.files[0];
        const maximo = 512 * 1024; // Se limita el tamaño a 512 Kb las imágenes.
        if (imagen.size <= maximo) {
            var lector = new FileReader();
            lector.onload = function (e) {
                const img = document.getElementById('blah');
                img.src = e.target.result;
                img.style.height = '200px';
            };
            lector.readAsDataURL(input.files[0]);
        } else {
            alert("La imagen seleccionada es muy grande... no debe superar los 512 Kb!");
        }
    }
}

// Para insertar la información en el modal de confirmar eliminación según el registro
document.addEventListener('DOMContentLoaded', function () {
    const confirmModal = document.getElementById('confirmModal');
    if (confirmModal) { // solo en las páginas que tienen el modal
        confirmModal.addEventListener('show.bs.modal', function (event) {
            const button = event.relatedTarget;
            document.getElementById('modalId').value = button.getAttribute('data-bs-id');
            document.getElementById('modalDescripcion').textContent = button.getAttribute('data-bs-descripcion');
        });
    }
});

// Para quitar los toast después de 4 segundos
setTimeout(() => {
    document.querySelectorAll('.toast').forEach(t => t.classList.remove('show'));
}, 4000);

/**
 * Agrega un producto al carrito (cantidad 1) sin recargar la página (guía semana 12).
 * @param {HTMLFormElement} formulario - El form que contiene el idProducto.
 */
function addCart(formulario) {
    var idProducto = $(formulario).find('input[name="idProducto"]').val();
    var ruta = $(formulario).attr('action') || '/carrito/agregar';

    // Seguridad: token CSRF que exige Spring Security en los POST
    var csrfToken = $("meta[name='_csrf']").attr("content");
    var csrfHeader = $("meta[name='_csrf_header']").attr("content");

    $.ajax({
        url: ruta,
        type: 'POST',
        data: {idProducto: idProducto},
        beforeSend: function (xhr) {
            if (csrfHeader && csrfToken) {
                xhr.setRequestHeader(csrfHeader, csrfToken);
            }
        },
        success: function (response) {
            // Actualiza el botón del carrito en el menú
            $("#resultBlock").html(response);
        },
        error: function (xhr) {
            alert("Error al agregar el producto: " + (xhr.responseText || 'Error en la conexión.'));
        }
    });
}
