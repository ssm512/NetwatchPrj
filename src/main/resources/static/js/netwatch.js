/* =========================================
   NetWatch Custom Scripts
   ========================================= */

// 삭제 확인 다이얼로그
document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('[data-confirm]').forEach(function (el) {
        el.addEventListener('click', function (e) {
            const message = el.getAttribute('data-confirm') || '정말 삭제하시겠습니까?';
            if (!confirm(message)) {
                e.preventDefault();
            }
        });
    });
});
