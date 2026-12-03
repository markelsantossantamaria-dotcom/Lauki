document.addEventListener('DOMContentLoaded', () => {
    const htmlEl = document.documentElement;

    /* 1. LÓGICA DEL SPLASH SCREEN */
    const splash = document.getElementById('lauki-splash');
    if (splash) {
        if (!sessionStorage.getItem('lauki_splash_visto')) {
            const logo = document.getElementById('splash-logo');
            const dot = document.getElementById('splash-dot');
            const progress = document.getElementById('splash-progress');

            requestAnimationFrame(() => {
                if (logo) logo.style.transform = 'scale(1)';
                if (progress) progress.style.width = '100%';
                if (dot) setTimeout(() => { dot.style.opacity = '1'; }, 700);
            });

            setTimeout(() => {
                splash.style.opacity = '0';
                setTimeout(() => {
                    splash.style.display = 'none';
                    sessionStorage.setItem('lauki_splash_visto', 'true');
                }, 300);
            }, 3000);
        } else {
            splash.style.display = 'none';
        }
    }

    /* 2. GESTIÓN DE TEMAS Y ACENTOS */
    const currentTheme = htmlEl.getAttribute('data-theme') || 'light';
    const currentAccent = htmlEl.getAttribute('data-accent') || 'magenta';

    const themeBtn = document.getElementById('theme-toggle');
    const accentBtns = document.querySelectorAll('[data-accent-option]');

    function updateControlsUI(theme, accent) {
        if (themeBtn) {
            const icon = themeBtn.querySelector('i');
            if (icon) {
                icon.className = theme === 'light' ? 'bi bi-moon' : 'bi bi-sun';
            }
        }
        accentBtns.forEach(btn => {
            if (btn.getAttribute('data-accent-option') === accent) {
                btn.classList.add('active');
            } else {
                btn.classList.remove('active');
            }
        });
    }

    updateControlsUI(currentTheme, currentAccent);

    if (themeBtn) {
        themeBtn.addEventListener('click', () => {
            const nextTheme = htmlEl.getAttribute('data-theme') === 'light' ? 'dark' : 'light';
            htmlEl.setAttribute('data-theme', nextTheme);
            localStorage.setItem('lauki-theme', nextTheme);
            updateControlsUI(nextTheme, htmlEl.getAttribute('data-accent') || 'magenta');
        });
    }

    accentBtns.forEach(btn => {
        btn.addEventListener('click', () => {
            const nextAccent = btn.getAttribute('data-accent-option');
            htmlEl.setAttribute('data-accent', nextAccent);
            localStorage.setItem('lauki-accent', nextAccent);
            updateControlsUI(htmlEl.getAttribute('data-theme') || 'light', nextAccent);
        });
    });

    /* 3. SIDEBAR COLAPSABLE (ESCRITORIO) Y RESPONSIVE (MÓVIL) */
    const sidebarToggleBtn = document.querySelector('[data-sidebar-toggle]');
    if (sidebarToggleBtn) {
        sidebarToggleBtn.addEventListener('click', () => {
            const currentState = htmlEl.getAttribute('data-sidebar') || 'expanded';
            const nextState = currentState === 'collapsed' ? 'expanded' : 'collapsed';
            htmlEl.setAttribute('data-sidebar', nextState);
            localStorage.setItem('lauki-sidebar', nextState);
        });
    }

    const mobileToggle = document.getElementById('mobile-menu-toggle');
    const sidebar = document.querySelector('.sidebar');
    const backdrop = document.getElementById('sidebar-backdrop');

    function toggleMobileMenu() {
        if (sidebar && backdrop) {
            sidebar.classList.toggle('sidebar--open');
            backdrop.classList.toggle('d-none');
        }
    }

    if (mobileToggle && backdrop) {
        mobileToggle.addEventListener('click', toggleMobileMenu);
        backdrop.addEventListener('click', toggleMobileMenu);
    }

    /* 4. MOSTRAR / OCULTAR CONTRASEÑA (INTERACCIÓN VISUAL UI) */
    const togglePasswordBtn = document.getElementById('toggle-password');
    const passwordInput = document.getElementById('password');

    if (togglePasswordBtn && passwordInput) {
        togglePasswordBtn.addEventListener('click', () => {
            const isPassword = passwordInput.getAttribute('type') === 'password';
            passwordInput.setAttribute('type', isPassword ? 'text' : 'password');
            const icon = togglePasswordBtn.querySelector('i');
            if (icon) {
                icon.className = isPassword ? 'bi bi-eye' : 'bi bi-eye-slash';
            }
        });
    }

    /* =========================================================================
       5. VALIDACIÓN EN CLIENTE DEL LOGIN (COMENTADA)
       Motivo: La validación de campos, formato y credenciales corresponde al 
       backend (AuthController.java en Spring Boot). Se deja comentada para no 
       interceptar el envío del formulario ni duplicar reglas del servidor.
       =========================================================================
    const loginForm = document.getElementById('login-form');
    if (loginForm) {
        loginForm.addEventListener('submit', (e) => {
            const emailInput = document.getElementById('email');
            const emailError = document.getElementById('email-error');
            const passwordError = document.getElementById('password-error');
            let isValid = true;

            if (emailInput) emailInput.classList.remove('is-invalid');
            if (passwordInput) passwordInput.classList.remove('is-invalid');
            if (emailError) emailError.classList.add('d-none');
            if (passwordError) passwordError.classList.add('d-none');

            if (emailInput && emailError) {
                const emailVal = emailInput.value.trim();
                if (!emailVal) {
                    emailInput.classList.add('is-invalid');
                    emailError.textContent = 'Campos requeridos';
                    emailError.classList.remove('d-none');
                    isValid = false;
                } else if (!emailVal.includes('@')) {
                    emailInput.classList.add('is-invalid');
                    emailError.textContent = 'Formato de correo inválido';
                    emailError.classList.remove('d-none');
                    isValid = false;
                }
            }

            if (passwordInput && passwordError) {
                if (!passwordInput.value.trim()) {
                    passwordInput.classList.add('is-invalid');
                    passwordError.textContent = 'Campos requeridos';
                    passwordError.classList.remove('d-none');
                    isValid = false;
                }
            }

            if (!isValid) {
                e.preventDefault();
            }
        });
    }
    */

    /* 6. GESTIÓN GENÉRICA DE MODALES (Nuevo Curso, Usuario, Grupo, Reto...) */
    let taskHistoryTrigger = null;
    document.querySelectorAll('[data-modal-open]').forEach(trigger => {
        trigger.addEventListener('click', () => {
            const targetId = trigger.getAttribute('data-modal-open');
            const modal = document.getElementById(targetId);
            if (modal) {
                modal.classList.remove('d-none');
                const firstInput = modal.querySelector('input:not([type="hidden"]), select, textarea');
                if (firstInput) setTimeout(() => firstInput.focus(), 50);
            }
        });
    });

    function closeAllModals() {
        document.querySelectorAll('.modal-overlay').forEach(modal => {
            modal.classList.add('d-none');
            const form = modal.querySelector('form');
            if (form) form.reset();
        });
        const errorBox = document.getElementById('cambiar-contrasena-error');
        if (errorBox) {
            errorBox.classList.add('d-none');
            errorBox.classList.remove('d-flex');
        }
        const fotoErrorBox = document.getElementById('cambiar-foto-error');
        if (fotoErrorBox) {
            fotoErrorBox.classList.add('d-none');
            fotoErrorBox.classList.remove('d-flex');
        }
        const formFoto = document.getElementById('form-cambiar-foto');
        const previewFoto = document.getElementById('preview-foto-perfil');
        const labelArchivo = document.getElementById('nombre-archivo-foto');
        if (formFoto && previewFoto) {
            const currentUrl = formFoto.dataset.currentFotoUrl || '';
            const currentInitials = formFoto.dataset.currentInitials || '';
            renderAvatarContent(previewFoto, currentUrl, currentInitials);
        }
        if (labelArchivo) {
            labelArchivo.textContent = 'JPG, PNG o WEBP · Máx. 2 MB';
        }
        document.querySelectorAll('[data-toggle-password]').forEach(btn => {
            const targetId = btn.getAttribute('data-toggle-password');
            const input = targetId ? document.getElementById(targetId) : null;
            if (input) input.setAttribute('type', 'password');
            const icon = btn.querySelector('i');
            if (icon) icon.className = 'bi bi-eye-slash';
        });
        const historyTrigger = taskHistoryTrigger;
        taskHistoryTrigger = null;
        historyTrigger?.focus();
    }

    document.querySelectorAll('[data-modal-close]').forEach(btn => {
        btn.addEventListener('click', closeAllModals);
    });

    document.querySelectorAll('.modal-overlay').forEach(overlay => {
        overlay.addEventListener('click', (e) => {
            if (e.target === overlay) closeAllModals();
        });
    });

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape') closeAllModals();
    });

    /* 7. SELECTORES DESPLEGABLES PERSONALIZADOS (Sincronizados con <select> nativo) */
    function resetCustomSelects() {
        document.querySelectorAll('[data-custom-select]').forEach(wrapper => {
            const nativeSelect = wrapper.querySelector('select');
            const triggerText = wrapper.querySelector('.lauki-select__value');
            const menu = wrapper.querySelector('.lauki-select__menu');
            wrapper.classList.remove('is-open');
            if (menu) menu.classList.add('d-none');
            if (nativeSelect && triggerText) {
                const defaultOpt = nativeSelect.options[0];
                triggerText.textContent = defaultOpt ? defaultOpt.textContent : 'Selecciona una opción';
                triggerText.classList.add('is-placeholder');
                if (menu) {
                    menu.querySelectorAll('.lauki-select__option').forEach((li, idx) => {
                        li.classList.toggle('is-selected', idx === 0);
                        const checkIcon = li.querySelector('i');
                        if (checkIcon) checkIcon.classList.toggle('d-none', idx !== 0);
                    });
                }
            }
        });
    }

    document.querySelectorAll('[data-custom-select]').forEach(wrapper => {
        const nativeSelect = wrapper.querySelector('select');
        const trigger = wrapper.querySelector('.lauki-select__trigger');
        const triggerText = wrapper.querySelector('.lauki-select__value');
        const menu = wrapper.querySelector('.lauki-select__menu');

        if (!nativeSelect || !trigger || !triggerText || !menu) return;
        const studentSelect = wrapper.closest('[data-student-selects]');

        function syncCustomSelectUI() {
            const selectedIndex = nativeSelect.selectedIndex;
            const selectedOpt = selectedIndex >= 0 ? nativeSelect.options[selectedIndex] : null;
            if (selectedOpt) {
                triggerText.textContent = selectedOpt.textContent;
                triggerText.classList.toggle('is-placeholder', selectedOpt.disabled || selectedOpt.value === '');
            }
            menu.querySelectorAll('.lauki-select__option').forEach((item, idx) => {
                item.classList.toggle('is-selected', idx === selectedIndex);
                const icon = item.querySelector('i');
                if (icon) icon.classList.toggle('d-none', idx !== selectedIndex);
            });
        }

        function resetMenuPosition() {
            menu.style.position = '';
            menu.style.top = '';
            menu.style.left = '';
            menu.style.right = '';
            menu.style.bottom = '';
            menu.style.width = '';
            menu.style.maxHeight = '';
            menu.style.zIndex = '';
        }

        function positionFloatingMenu() {
            const inModal = !!wrapper.closest('.modal-card');
            const inGroupCard = !!wrapper.closest('.group-card');
            const inPromocionRow = !!wrapper.closest('.fila-alumno');
            if (!inModal && !inGroupCard && !inPromocionRow) {
                resetMenuPosition();
                return;
            }
            const rect = trigger.getBoundingClientRect();
            const openDown = wrapper.classList.contains('lauki-select--down');
            menu.style.position = 'fixed';
            menu.style.left = `${rect.left}px`;
            menu.style.right = 'auto';
            menu.style.width = `${rect.width}px`;
            menu.style.zIndex = '1070';
            if (openDown) {
                const spaceBelow = window.innerHeight - rect.bottom - 16;
                menu.style.top = `${rect.bottom + 6}px`;
                menu.style.bottom = 'auto';
                menu.style.maxHeight = `${Math.max(120, Math.min(220, spaceBelow))}px`;
            } else {
                const spaceAbove = rect.top - 16;
                menu.style.top = 'auto';
                menu.style.bottom = `${window.innerHeight - rect.top + 6}px`;
                menu.style.maxHeight = `${Math.max(120, Math.min(220, spaceAbove))}px`;
            }
        }

        function closeSelectMenu() {
            wrapper.classList.remove('is-open');
            menu.classList.add('d-none');
            resetMenuPosition();
        }

        function rebuildCustomSelectMenu() {
            menu.replaceChildren();
            Array.from(nativeSelect.options).forEach((opt) => {
                const li = document.createElement('li');
                li.className = 'lauki-select__option' + (opt.selected ? ' is-selected' : '');
                if (opt.disabled) {
                    li.classList.add('opacity-50');
                    li.style.pointerEvents = 'none';
                }
                li.setAttribute('role', 'option');
                // Administración recibe el texto ya escapado en el option generado con th:text.
                const label = studentSelect ? '' : opt.innerHTML;
                li.innerHTML = `<span>${label}</span><i class="bi bi-check-circle ${opt.selected ? '' : 'd-none'}"></i>`;
                if (studentSelect) li.querySelector('span').textContent = opt.textContent;

                li.addEventListener('click', () => {
                    if (opt.disabled) return;
                    nativeSelect.value = opt.value;
                    syncCustomSelectUI();
                    closeSelectMenu();
                    nativeSelect.dispatchEvent(new Event('change', { bubbles: true }));
                });

                menu.appendChild(li);
            });
            syncCustomSelectUI();
        }

        rebuildCustomSelectMenu();
        nativeSelect.addEventListener('change', syncCustomSelectUI);
        nativeSelect.addEventListener('rebuild-custom-select', rebuildCustomSelectMenu);

        trigger.addEventListener('click', (e) => {
            e.stopPropagation();
            const isOpen = wrapper.classList.contains('is-open');
            document.querySelectorAll('[data-custom-select]').forEach(other => {
                other.classList.remove('is-open');
                const otherMenu = other.querySelector('.lauki-select__menu');
                if (otherMenu) {
                    otherMenu.classList.add('d-none');
                    otherMenu.style.position = '';
                    otherMenu.style.top = '';
                    otherMenu.style.left = '';
                    otherMenu.style.right = '';
                    otherMenu.style.bottom = '';
                    otherMenu.style.width = '';
                    otherMenu.style.maxHeight = '';
                    otherMenu.style.zIndex = '';
                }
            });
            if (!isOpen) {
                wrapper.classList.add('is-open');
                menu.classList.remove('d-none');
                positionFloatingMenu();
            }
        });

        window.addEventListener('resize', () => {
            if (wrapper.classList.contains('is-open')) {
                positionFloatingMenu();
            }
        });

        window.addEventListener('scroll', () => {
            if (wrapper.classList.contains('is-open')) {
                positionFloatingMenu();
            }
        }, { passive: true });

        const modalCard = wrapper.closest('.modal-card');
        if (modalCard) {
            modalCard.addEventListener('scroll', () => {
                if (wrapper.classList.contains('is-open')) {
                    positionFloatingMenu();
                }
            });
        }
    });

    document.addEventListener('click', () => {
        document.querySelectorAll('[data-custom-select]').forEach(wrapper => {
            wrapper.classList.remove('is-open');
            const m = wrapper.querySelector('.lauki-select__menu');
            if (m) {
                m.classList.add('d-none');
                m.style.position = '';
                m.style.top = '';
                m.style.left = '';
                m.style.right = '';
                m.style.bottom = '';
                m.style.width = '';
                m.style.maxHeight = '';
                m.style.zIndex = '';
            }
        });
    });

    /* 8. PRECARGA DE DATOS EN MODALES DE EDICIÓN */
    document.querySelectorAll('[data-modal-open="modal-editar-curso"]').forEach(btn => {
        btn.addEventListener('click', () => {
            const idInput = document.getElementById('edit-curso-id');
            const nombreInput = document.getElementById('edit-curso-nombre');
            const periodoInput = document.getElementById('edit-curso-periodo');
            const activoInput = document.getElementById('edit-curso-activo');

            if (idInput) idInput.value = btn.getAttribute('data-curso-id') || '';
            if (nombreInput) nombreInput.value = btn.getAttribute('data-curso-nombre') || '';
            if (periodoInput) periodoInput.value = btn.getAttribute('data-curso-periodo') || '';
            if (activoInput) {
                activoInput.value = btn.getAttribute('data-curso-activo') || 'true';
                activoInput.dispatchEvent(new Event('change'));
            }
        });
    });

    document.querySelectorAll('[data-modal-open="modal-editar-reto"]').forEach(btn => {
        btn.addEventListener('click', () => {
            const idInput = document.getElementById('edit-reto-id');
            const nombreInput = document.getElementById('edit-reto-nombre');
            const descInput = document.getElementById('edit-reto-descripcion');
            const cursoSelect = document.getElementById('edit-reto-curso');

            if (idInput) idInput.value = btn.getAttribute('data-reto-id') || '';
            if (nombreInput) nombreInput.value = btn.getAttribute('data-reto-nombre') || '';
            if (descInput) descInput.value = btn.getAttribute('data-reto-descripcion') || '';
            if (cursoSelect) {
                cursoSelect.value = btn.getAttribute('data-reto-curso-id') || '';
                cursoSelect.dispatchEvent(new Event('change'));
            }
        });
    });

    /* 8.1 GESTIÓN DE GRUPOS POR CURSO (/admin/grupos) */
    function initGruposPorCurso() {
        document.querySelectorAll('.course-group-card').forEach(card => {
            const groups = card.querySelectorAll('.group-card');
            const grid = card.querySelector('.group-grid');
            const emptyState = card.querySelector('.empty-state-grupos');
            const badge = card.querySelector('[data-group-count-badge]');

            if (badge) {
                badge.textContent = `${groups.length} ${groups.length === 1 ? 'Grupo' : 'Grupos'}`;
            }

            if (groups.length === 0) {
                if (grid) grid.classList.add('d-none');
                if (emptyState) emptyState.classList.remove('d-none');
            } else {
                if (grid) grid.classList.remove('d-none');
                if (emptyState) emptyState.classList.add('d-none');
            }
        });

        const sinCursoSection = document.getElementById('seccion-grupos-sin-curso');
        if (sinCursoSection) {
            const sinCursoCards = sinCursoSection.querySelectorAll('.group-card--sin-curso');
            const badge = sinCursoSection.querySelector('[data-sin-curso-count]');
            if (badge) {
                badge.textContent = `${sinCursoCards.length} ${sinCursoCards.length === 1 ? 'Grupo' : 'Grupos'}`;
            }
            if (sinCursoCards.length > 0) {
                sinCursoSection.classList.remove('d-none');
            } else {
                sinCursoSection.classList.add('d-none');
            }
        }
    }

    initGruposPorCurso();

    const retoSelectEl = document.getElementById('grupo-reto');
    let listaOpcionesRetos = [];
    if (retoSelectEl) {
        listaOpcionesRetos = Array.from(retoSelectEl.options)
            .filter((_, idx) => idx > 0)
            .map(opt => ({
                id: opt.value,
                nombre: opt.textContent.trim(),
                cursoId: opt.getAttribute('data-curso-id') || ''
            }));
    }

    document.querySelectorAll('[data-action="abrir-modal-nuevo-grupo-curso"]').forEach(btn => {
        btn.addEventListener('click', (e) => {
            e.stopPropagation();
            const cursoId = String(btn.getAttribute('data-curso-id') || '');
            const cursoNombre = btn.getAttribute('data-curso-nombre');

            const collapseEl = document.querySelector(`#curso-grupos-${cursoId}`);
            const header = document.querySelector(`[data-bs-target="#curso-grupos-${cursoId}"]`);
            const chevron = header?.querySelector('.course-accordion-chevron');

            if (collapseEl && !collapseEl.classList.contains('show')) {
                const bsCollapse = bootstrap.Collapse.getOrCreateInstance(collapseEl, { toggle: false });
                bsCollapse.show();
                if (header) header.setAttribute('aria-expanded', 'true');
                if (chevron) chevron.style.transform = 'rotate(90deg)';
            }

            const badge = document.getElementById('modal-grupo-curso-badge');
            if (badge) {
                badge.textContent = `Curso: ${cursoNombre}`;
                badge.setAttribute('data-active-curso-id', cursoId);
            }

            const retoSelect = document.getElementById('grupo-reto');
            const avisoVacio = document.getElementById('grupo-reto-vacio');
            const submitBtn = document.getElementById('btn-submit-grupo');

            if (retoSelect) {
                retoSelect.innerHTML = '<option value="" selected disabled>Selecciona un reto</option>';
                const filtrados = listaOpcionesRetos.filter(r => String(r.cursoId) === cursoId);

                filtrados.forEach(r => {
                    const opt = document.createElement('option');
                    opt.value = r.id;
                    opt.textContent = r.nombre;
                    opt.setAttribute('data-curso-id', r.cursoId);
                    retoSelect.appendChild(opt);
                });

                retoSelect.dispatchEvent(new Event('rebuild-custom-select'));

                if (filtrados.length === 0) {
                    if (avisoVacio) avisoVacio.classList.remove('d-none');
                    if (submitBtn) submitBtn.disabled = true;
                } else {
                    if (avisoVacio) avisoVacio.classList.add('d-none');
                    if (submitBtn) submitBtn.disabled = false;
                }
            }

            const modal = document.getElementById('modal-nuevo-grupo');
            if (modal) {
                modal.classList.remove('d-none');
                const nombreInput = document.getElementById('grupo-nombre');
                if (nombreInput) {
                    nombreInput.value = '';
                    setTimeout(() => nombreInput.focus(), 50);
                }
            }
        });
    });

    document.querySelectorAll('[data-action="abrir-modal-editar-grupo"]').forEach(btn => {
        btn.addEventListener('click', (e) => {
            e.stopPropagation();
            const grupoId = btn.getAttribute('data-grupo-id') || '';
            const grupoNombre = btn.getAttribute('data-grupo-nombre') || '';
            const retoIdActual = String(btn.getAttribute('data-reto-id') || '');
            const cursoId = String(btn.getAttribute('data-curso-id') || '');
            const cursoNombre = btn.getAttribute('data-curso-nombre') || 'Sin curso';

            const badge = document.getElementById('modal-editar-grupo-curso-badge');
            if (badge) {
                badge.textContent = `Curso: ${cursoNombre}`;
                badge.setAttribute('data-active-curso-id', cursoId);
            }

            const idInput = document.getElementById('edit-grupo-id');
            const nombreInput = document.getElementById('edit-grupo-nombre');
            const retoSelect = document.getElementById('edit-grupo-reto');
            const avisoVacio = document.getElementById('edit-grupo-reto-vacio');
            const submitBtn = document.getElementById('btn-submit-editar-grupo');

            if (idInput) idInput.value = grupoId;
            if (nombreInput) nombreInput.value = grupoNombre;

            if (retoSelect) {
                retoSelect.innerHTML = '<option value="" disabled>Selecciona un reto</option>';
                const filtrados = cursoId
                    ? listaOpcionesRetos.filter(r => String(r.cursoId) === cursoId)
                    : listaOpcionesRetos;

                filtrados.forEach(r => {
                    const opt = document.createElement('option');
                    opt.value = r.id;
                    opt.textContent = r.nombre;
                    opt.setAttribute('data-curso-id', r.cursoId);
                    if (String(r.id) === retoIdActual) {
                        opt.selected = true;
                    }
                    retoSelect.appendChild(opt);
                });

                if (retoIdActual) {
                    retoSelect.value = retoIdActual;
                } else {
                    retoSelect.selectedIndex = 0;
                }

                retoSelect.dispatchEvent(new Event('rebuild-custom-select'));

                if (filtrados.length === 0) {
                    if (avisoVacio) avisoVacio.classList.remove('d-none');
                    if (submitBtn) submitBtn.disabled = true;
                } else {
                    if (avisoVacio) avisoVacio.classList.add('d-none');
                    if (submitBtn) submitBtn.disabled = false;
                }
            }

            const modal = document.getElementById('modal-editar-grupo');
            if (modal) {
                modal.classList.remove('d-none');
                if (nombreInput) {
                    setTimeout(() => nombreInput.focus(), 50);
                }
            }
        });
    });

    localStorage.removeItem('lauki_grupos_desplegados');

    const pendingOpenTarget = sessionStorage.getItem('lauki_grupos_open_on_reload');
    if (pendingOpenTarget) {
        sessionStorage.removeItem('lauki_grupos_open_on_reload');
        const targetEl = document.querySelector(pendingOpenTarget);
        if (targetEl) {
            targetEl.classList.add('show');
            const header = document.querySelector(`[data-bs-target="${pendingOpenTarget}"]`);
            if (header) {
                header.setAttribute('aria-expanded', 'true');
                const chevron = header.querySelector('.course-accordion-chevron');
                if (chevron) chevron.style.transform = 'rotate(90deg)';
            }
        }
    }

    document.querySelectorAll('.course-accordion-header').forEach(header => {
        const targetId = header.getAttribute('data-bs-target');
        const collapseEl = targetId ? document.querySelector(targetId) : null;
        const chevron = header.querySelector('.course-accordion-chevron');
        if (!collapseEl) return;

        header.addEventListener('click', (e) => {
            if (e.target.closest('button') || e.target.closest('[data-action]') || e.target.closest('[data-stop-accordion]')) {
                return;
            }
            const bsCollapse = bootstrap.Collapse.getOrCreateInstance(collapseEl, { toggle: false });
            bsCollapse.toggle();
        });

        collapseEl.addEventListener('show.bs.collapse', () => {
            header.setAttribute('aria-expanded', 'true');
            if (chevron) chevron.style.transform = 'rotate(90deg)';
        });

        collapseEl.addEventListener('hide.bs.collapse', () => {
            header.setAttribute('aria-expanded', 'false');
            if (chevron) chevron.style.transform = 'rotate(0deg)';
        });
    });

    document.addEventListener('submit', (e) => {
        const form = e.target;

        const confirmMessage = form.getAttribute('data-confirm-message');
        if (confirmMessage && !window.confirm(confirmMessage)) {
            e.preventDefault();
            return;
        }

        if (form.classList.contains('group-card__form')) {
            const selectAlumno = form.querySelector('select[name="usuarioId"]');
            if (selectAlumno && !selectAlumno.value) {
                e.preventDefault();
                form.querySelector('.lauki-select__trigger')?.click();
                return;
            }
        }

        if (form.closest('#modal-nuevo-grupo') || form.closest('#modal-editar-grupo')) {
            const inputNombre = form.querySelector('input[name="nombre"]');
            if (inputNombre && !inputNombre.value.trim()) {
                e.preventDefault();
                inputNombre.focus();
                return;
            }
            const selectReto = form.querySelector('select[name="retoId"]');
            if (selectReto && !selectReto.value) {
                e.preventDefault();
                form.querySelector('.lauki-select__trigger')?.click();
                return;
            }
        }

        const courseCard = form.closest('.course-group-card');
        const sinCursoCard = form.closest('#seccion-grupos-sin-curso');

        if (courseCard) {
            const cursoId = courseCard.getAttribute('data-curso-id');
            if (cursoId) {
                sessionStorage.setItem('lauki_grupos_open_on_reload', `#curso-grupos-${cursoId}`);
            }
            sessionStorage.setItem('lauki_grupos_scroll_pos', String(window.scrollY));
        } else if (sinCursoCard) {
            sessionStorage.setItem('lauki_grupos_open_on_reload', '#curso-grupos-sin-curso');
            sessionStorage.setItem('lauki_grupos_scroll_pos', String(window.scrollY));
        } else if (form.closest('#modal-nuevo-grupo')) {
            const modalBadge = document.getElementById('modal-grupo-curso-badge');
            const match = modalBadge?.getAttribute('data-active-curso-id');
            if (match) {
                sessionStorage.setItem('lauki_grupos_open_on_reload', `#curso-grupos-${match}`);
            }
            sessionStorage.setItem('lauki_grupos_scroll_pos', String(window.scrollY));
        } else if (form.closest('#modal-editar-grupo')) {
            const modalBadge = document.getElementById('modal-editar-grupo-curso-badge');
            const match = modalBadge?.getAttribute('data-active-curso-id');
            if (match) {
                sessionStorage.setItem('lauki_grupos_open_on_reload', `#curso-grupos-${match}`);
            }
            sessionStorage.setItem('lauki_grupos_scroll_pos', String(window.scrollY));
        }
    });

    document.querySelectorAll('[data-open-group-board]').forEach(link => {
        link.addEventListener('click', () => {
            const courseCard = link.closest('.course-group-card');
            const sinCursoCard = link.closest('#seccion-grupos-sin-curso');
            if (courseCard) {
                const cursoId = courseCard.getAttribute('data-curso-id');
                if (cursoId) {
                    sessionStorage.setItem('lauki_grupos_open_on_reload', `#curso-grupos-${cursoId}`);
                }
                sessionStorage.setItem('lauki_grupos_scroll_pos', String(window.scrollY));
            } else if (sinCursoCard) {
                sessionStorage.setItem('lauki_grupos_open_on_reload', '#curso-grupos-sin-curso');
                sessionStorage.setItem('lauki_grupos_scroll_pos', String(window.scrollY));
            }
        });
    });

    const savedScrollPos = sessionStorage.getItem('lauki_grupos_scroll_pos');
    if (savedScrollPos !== null) {
        sessionStorage.removeItem('lauki_grupos_scroll_pos');
        window.scrollTo({ top: parseInt(savedScrollPos, 10), behavior: 'instant' });
    }

    /* 9. TABLERO KANBAN (ROL ESTUDIANTE: Filtro de fase, Modales de tarea y Drag & Drop) */
    function showLaukiToast(message, type = 'success', { plainText = false } = {}) {
        let container = document.getElementById('lauki-toast-container');
        if (!container) {
            container = document.createElement('div');
            container.id = 'lauki-toast-container';
            document.body.appendChild(container);
        }
        const toast = document.createElement('div');
        toast.className = `toast-lauki ${type === 'error' ? 'toast-lauki--error' : 'toast-lauki--success'}`;
        toast.setAttribute('role', type === 'error' ? 'alert' : 'status');
        const iconClass = type === 'error' ? 'bi-exclamation-circle-fill' : 'bi-check-circle-fill';
        const iconColor = type === 'error' ? 'var(--color-error)' : 'var(--color-success)';
        toast.innerHTML = `
            <i class="bi ${iconClass}" style="color: ${iconColor}; font-size: 16px;"></i>
            <span>${plainText ? '' : message}</span>
            <button type="button" class="icon-btn ms-auto" aria-label="Cerrar aviso">
                <i class="bi bi-x-lg" style="font-size: 12px;"></i>
            </button>
        `;
        if (plainText) toast.querySelector('span').textContent = message;
        toast.querySelector('button').addEventListener('click', () => toast.remove());
        container.appendChild(toast);
        setTimeout(() => {
            toast.style.opacity = '0';
            toast.style.transition = 'opacity 0.25s ease';
            setTimeout(() => toast.remove(), 250);
        }, 4000);
    }

    document.addEventListener('click', (e) => {
        const closeBtn = e.target.closest('[data-toast-close]');
        if (closeBtn) {
            closeBtn.closest('.toast-lauki')?.remove();
        }
    });

    document.querySelectorAll('select[data-auto-submit]').forEach(select => {
        select.addEventListener('change', () => {
            select.form?.submit();
        });
    });

    document.querySelectorAll('#lauki-toast-container .toast-lauki').forEach(toast => {
        setTimeout(() => {
            if (!toast.isConnected) return;
            toast.style.opacity = '0';
            toast.style.transition = 'opacity 0.25s ease';
            setTimeout(() => toast.remove(), 250);
        }, 5000);
    });

    function renderAvatarContent(container, fotoUrl, initials, altText) {
        if (!container) return;
        container.replaceChildren();
        if (fotoUrl) {
            const img = document.createElement('img');
            img.src = fotoUrl;
            img.alt = altText || initials || '';
            img.className = 'avatar__img';
            container.appendChild(img);
        } else {
            const span = document.createElement('span');
            span.textContent = initials || '';
            container.appendChild(span);
        }
    }

    function syncCollaboratorsPicker(selectEl) {
        if (!selectEl) return;
        const picker = document.querySelector(`[data-collaborators-picker="${selectEl.id}"]`);
        if (!picker) return;
        const responsableId = selectEl.value || '';
        picker.querySelectorAll('.collaborator-chip').forEach(chip => {
            const input = chip.querySelector('input[type="checkbox"]');
            if (!input) return;
            const isResponsable = responsableId !== '' && chip.getAttribute('data-member-id') === responsableId;
            if (isResponsable) {
                input.checked = false;
                input.disabled = true;
            } else {
                input.disabled = false;
            }
            chip.classList.toggle('is-disabled', isResponsable);
            chip.classList.toggle('is-checked', input.checked);
        });
    }

    document.querySelectorAll('.collaborators-picker .collaborator-chip__input').forEach(input => {
        input.addEventListener('change', () => {
            input.closest('.collaborator-chip')?.classList.toggle('is-checked', input.checked);
        });
    });

    function updateResponsablePreview(selectEl) {
        if (!selectEl) return;
        syncCollaboratorsPicker(selectEl);
        const preview = document.querySelector(`[data-responsable-preview="${selectEl.id}"]`);
        if (!preview) return;
        const selectedOpt = selectEl.options[selectEl.selectedIndex];
        if (!selectEl.value || !selectedOpt) {
            preview.className = 'task-card__avatar task-card__avatar--unassigned';
            preview.innerHTML = '<i class="bi bi-exclamation-triangle"></i>';
        } else {
            const fotoUrl = selectedOpt.getAttribute('data-foto-url') || '';
            const rol = selectedOpt.getAttribute('data-rol') || '';
            const parts = selectedOpt.textContent.trim().split(/\s+/);
            const initials = ((parts[0]?.[0] || '') + (parts[1]?.[0] || '')).toUpperCase();
            preview.className = 'task-card__avatar' + (rol ? ` avatar-role--${rol}` : '');
            renderAvatarContent(preview, fotoUrl, initials, selectedOpt.textContent.trim());
        }
    }

    ['nueva-tarea-responsable', 'edit-tarea-responsable'].forEach(id => {
        const sel = document.getElementById(id);
        if (!sel) return;
        const wrapper = sel.closest('[data-custom-select]');
        wrapper?.querySelectorAll('.lauki-select__option').forEach(li => {
            li.addEventListener('click', () => updateResponsablePreview(sel));
        });
    });

    // Sincronizar helper para establecer valor en custom selects dinámicamente
    function setCustomSelectValue(selectEl, value) {
        if (!selectEl) return;
        selectEl.value = value ?? '';
        const wrapper = selectEl.closest('[data-custom-select]');
        const triggerText = wrapper?.querySelector('.lauki-select__value');
        const menu = wrapper?.querySelector('.lauki-select__menu');
        const selectedIndex = selectEl.selectedIndex;

        if (triggerText && selectedIndex >= 0) {
            const opt = selectEl.options[selectedIndex];
            triggerText.textContent = opt.textContent;
            triggerText.classList.toggle('is-placeholder', opt.disabled);
        }
        if (menu) {
            menu.querySelectorAll('.lauki-select__option').forEach((li, idx) => {
                li.classList.toggle('is-selected', idx === selectedIndex);
                li.querySelector('i')?.classList.toggle('d-none', idx !== selectedIndex);
            });
        }
        updateResponsablePreview(selectEl);
    }

    // Actualizar contadores de columnas del Kanban
    function updateKanbanCounts() {
        document.querySelectorAll('.kanban--board .kanban__column').forEach(col => {
            const visibleCards = Array.from(col.querySelectorAll('.task-card'))
                .filter(card => !card.classList.contains('d-none'));
            const counter = col.querySelector('.kanban__column-count');
            if (counter) counter.textContent = visibleCards.length;
        });
    }

    // Filtro por fase en cabecera de Mi Tablero (incluye preselección por ?faseId= desde Fases del Reto)
    const phaseFilterWrapper = document.querySelector('[data-board-phase-filter]');
    if (phaseFilterWrapper) {
        const phaseSelect = phaseFilterWrapper.querySelector('#filtro-fase-select');

        function applyBoardPhaseFilter(selectedPhase) {
            const filterId = Array.from(phaseSelect.options).some(opt => opt.value === selectedPhase)
                && selectedPhase !== 'todas' ? selectedPhase : '';
            setCustomSelectValue(phaseSelect, filterId || 'todas');
            document.querySelectorAll('.kanban--board .task-card').forEach(card => {
                const cardPhase = card.getAttribute('data-task-fase-id');
                card.classList.toggle('d-none', Boolean(filterId && cardPhase !== filterId));
            });
            document.querySelectorAll('input[name="faseFiltroId"]').forEach(input => {
                input.value = filterId;
            });
            updateKanbanCounts();

            const url = new URL(window.location.href);
            if (filterId) {
                url.searchParams.set('faseId', filterId);
            } else {
                url.searchParams.delete('faseId');
            }
            if (url.href !== window.location.href && url.protocol !== 'file:') {
                window.history.replaceState(window.history.state, '', url);
            }
        }

        applyBoardPhaseFilter(new URLSearchParams(window.location.search).get('faseId') || phaseSelect.value);
        window.addEventListener('popstate', () => {
            applyBoardPhaseFilter(new URLSearchParams(window.location.search).get('faseId'));
        });
        phaseFilterWrapper.querySelectorAll('.lauki-select__option').forEach(li => {
            li.addEventListener('click', () => {
                applyBoardPhaseFilter(phaseSelect.value);
            });
        });
        phaseSelect.addEventListener('change', () => applyBoardPhaseFilter(phaseSelect.value));
        document.querySelector('[data-modal-open="modal-nueva-tarea"]')?.addEventListener('click', () => {
            const newTaskPhase = document.getElementById('nueva-tarea-fase');
            setCustomSelectValue(newTaskPhase, phaseSelect.value === 'todas' ? '' : phaseSelect.value);
            const newResp = document.getElementById('nueva-tarea-responsable');
            setCustomSelectValue(newResp, '');
            document.querySelectorAll('[data-collaborators-picker="nueva-tarea-responsable"] input[type="checkbox"]').forEach(cb => {
                cb.checked = false;
            });
            syncCollaboratorsPicker(newResp);
        });
    }

    document.querySelectorAll('.task-card').forEach(card => {
        const isReadonlyBoard = card.closest('.kanban--board')?.dataset.boardReadonly === 'true';

        const openEdit = () => {
            if (isReadonlyBoard) return;
            const modal = document.getElementById('modal-editar-tarea');
            if (!modal) return;
            document.getElementById('edit-tarea-id').value = card.getAttribute('data-task-id') || '';
            document.getElementById('edit-tarea-titulo').value = card.getAttribute('data-task-titulo') || '';
            setCustomSelectValue(document.getElementById('edit-tarea-fase'), card.getAttribute('data-task-fase-id'));
            const editResp = document.getElementById('edit-tarea-responsable');
            setCustomSelectValue(editResp, card.getAttribute('data-task-responsable-id'));
            const colabIds = new Set(
                (card.getAttribute('data-task-colaboradores-ids') || '')
                    .split(',')
                    .map(s => s.trim())
                    .filter(Boolean)
            );
            document.querySelectorAll('[data-collaborators-picker="edit-tarea-responsable"] input[type="checkbox"]').forEach(cb => {
                cb.checked = colabIds.has(cb.value);
            });
            syncCollaboratorsPicker(editResp);
            modal.classList.remove('d-none');
        };

        if (!isReadonlyBoard) {
            card.addEventListener('click', openEdit);
        }

        card.querySelector('[data-open-desc-task]')?.addEventListener('click', (e) => {
            e.stopPropagation();
            const modal = document.getElementById('modal-descripcion-tarea');
            if (!modal) return;
            const descIdInput = document.getElementById('desc-tarea-id');
            if (descIdInput) descIdInput.value = card.getAttribute('data-task-id') || '';
            const descTitle = document.getElementById('modal-desc-tarea-title');
            if (isReadonlyBoard && descTitle) {
                descTitle.textContent = card.getAttribute('data-task-titulo') || 'Descripción de la tarea';
            }
            document.getElementById('desc-tarea-subtitle').textContent = card.getAttribute('data-task-fase-label') || '';
            document.getElementById('desc-tarea-texto').value = card.getAttribute('data-task-descripcion') || '';
            modal.classList.remove('d-none');
        });
    });

    // Arrastre de tarjetas del Kanban
    const boardSection = document.querySelector('.kanban--board');
    if (boardSection) {
        let draggedCard = null;
        let pendingBlockCard = null;
        const pendingTaskRequests = new WeakSet();
        const commentDrafts = new Map();
        const commentsModal = document.getElementById('modal-comentarios-tarea');
        const commentsForm = document.getElementById('form-comentar-tarea');
        const commentInput = document.getElementById('nuevo-comentario-texto');
        const commentSubmit = commentsForm?.querySelector('button[type="submit"]');
        const commentError = document.getElementById('comentario-tarea-error');
        const historyModal = document.getElementById('modal-historial-tarea');
        const historyClose = historyModal?.querySelector('[data-modal-close]');
        const historyList = document.getElementById('task-logs-list');
        const baseTaskUrl = boardSection.getAttribute('data-move-url');
        let commentsCard = null;
        let historyCard = null;

        function showTaskEntries(card, templateSelector, listId, emptyId) {
            const entries = card.querySelector(templateSelector)?.content;
            const content = entries?.firstElementChild ? entries : document.getElementById(emptyId).content;
            document.getElementById(listId).replaceChildren(content.cloneNode(true));
        }

        function showComments(card) {
            showTaskEntries(card, 'template[data-task-comments]', 'comments-list-container', 'comments-empty-template');
            document.getElementById('comments-list-container').scrollTop = 0;
        }

        function showTaskHistory(card) {
            showTaskEntries(card, 'template[data-task-logs]', 'task-logs-list', 'task-logs-empty-template');
        }

        function syncCommentControls(card) {
            if (commentsCard !== card || !commentSubmit || !commentInput) return;
            const pending = pendingTaskRequests.has(card);
            commentSubmit.disabled = pending;
            commentInput.readOnly = pending;
        }

        if (historyModal) {
            document.addEventListener('keydown', (e) => {
                if (!taskHistoryTrigger || e.key !== 'Tab') return;
                e.preventDefault();
                const next = document.activeElement === historyClose ? historyList : historyClose;
                next.focus();
            });
            document.addEventListener('focusin', (e) => {
                if (taskHistoryTrigger && !historyModal.contains(e.target)) historyClose.focus();
            });
        }

        function buildLogEntry(log, showEvent) {
            const article = document.createElement('article');
            article.className = 'mb-3';
            const header = document.createElement('div');
            header.className = 'd-flex flex-wrap justify-content-between gap-2 small';
            const author = document.createElement('strong');
            author.textContent = log.responsableNombre;
            const time = document.createElement('time');
            time.dateTime = log.fechaRegistro;
            const [year, month, day] = log.fechaRegistro.slice(0, 10).split('-');
            time.textContent = `${day}/${month}/${year} ${log.fechaRegistro.slice(11, 16)}`;
            header.append(author, time);
            article.append(header);
            if (showEvent) {
                const event = document.createElement('p');
                event.className = 'task-log-event';
                event.textContent = log.tipoEvento[0] + log.tipoEvento.slice(1).toLowerCase();
                if (log.estadoNuevo) {
                    event.textContent += ' · ' + log.estadoNuevo.toLowerCase().replaceAll('_', ' ');
                }
                article.append(event);
            }
            if (log.comentario != null) {
                const text = document.createElement('p');
                text.className = 'm-0 text-break';
                text.style.whiteSpace = 'pre-wrap';
                text.textContent = log.comentario;
                article.append(text);
            }
            return article;
        }

        function syncTaskLogs(card, task) {
            const logs = [...task.logs].sort((a, b) => b.fechaRegistro.localeCompare(a.fechaRegistro));
            const comments = logs.filter(log => log.tipoEvento === 'COMENTARIO');
            card.querySelector('template[data-task-logs]').content
                .replaceChildren(...logs.map(log => buildLogEntry(log, true)));
            card.querySelector('template[data-task-comments]').content
                .replaceChildren(...comments.map(log => buildLogEntry(log, false)));

            const indicator = card.querySelector('[data-open-comments-task]');
            const counter = indicator.querySelector('[data-task-comment-count]');
            counter.textContent = task.totalComentarios;
            indicator.classList.toggle('is-filled', task.totalComentarios > 0);
            if (commentsCard === card && !commentsModal.classList.contains('d-none')) showComments(card);
            if (historyCard === card && !historyModal.classList.contains('d-none')) showTaskHistory(card);
        }

        async function postTaskForm(card, operation, fields, fallbackMessage) {
            const headers = { Accept: 'application/json' };
            const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
            if (csrfToken) headers['X-CSRF-TOKEN'] = csrfToken;

            let response;
            try {
                response = await fetch(`${baseTaskUrl}/${encodeURIComponent(card.dataset.taskId)}/${operation}`, {
                    method: 'POST',
                    headers,
                    body: new URLSearchParams(fields)
                });
            } catch {
                throw new Error('No se pudo conectar con el servidor');
            }
            if (response.redirected || response.status === 401) {
                throw new Error('Vuelve a iniciar sesión para continuar');
            }
            const isJson = response.headers.get('Content-Type')?.includes('application/json');
            const data = isJson ? await response.json().catch(() => null) : null;
            if (!response.ok) throw new Error(data?.mensaje || fallbackMessage);
            if (String(data?.id) !== card.dataset.taskId || typeof data.estado !== 'string'
                    || !Number.isInteger(data.totalComentarios) || !Array.isArray(data.logs)
                    || !data.logs.every(log => typeof log?.fechaRegistro === 'string'
                        && typeof log.tipoEvento === 'string' && log.tipoEvento.length > 0
                        && (log.estadoNuevo == null || typeof log.estadoNuevo === 'string'))) {
                throw new Error('El servidor devolvió datos de tarea no válidos');
            }
            return data;
        }

        boardSection.querySelectorAll('.task-card').forEach(card => {
            card.querySelector('[data-open-comments-task]')?.addEventListener('click', (e) => {
                e.stopPropagation();
                commentsCard = card;
                const commentsIdInput = document.getElementById('comments-tarea-id');
                if (commentsIdInput) commentsIdInput.value = card.dataset.taskId || '';
                document.getElementById('modal-comments-tarea-title').textContent = card.dataset.taskTitulo || 'Comentarios';
                if (commentInput) commentInput.value = commentDrafts.get(card.dataset.taskId) ?? '';
                syncCommentControls(card);
                commentError?.classList.add('d-none');
                showComments(card);
                commentsModal.classList.remove('d-none');
            });

            card.querySelector('[data-open-task-logs]')?.addEventListener('click', (e) => {
                e.stopPropagation();
                historyCard = card;
                taskHistoryTrigger = e.currentTarget;
                document.getElementById('modal-historial-tarea-title').textContent = card.dataset.taskTitulo;
                showTaskHistory(card);
                historyModal.classList.remove('d-none');
                historyClose.focus();
            });
        });

        commentInput?.addEventListener('input', () => {
            if (commentsCard) commentDrafts.set(commentsCard.dataset.taskId, commentInput.value);
        });

        commentsForm?.addEventListener('submit', async (e) => {
            if (!baseTaskUrl || !commentsCard?.dataset.taskId) return;
            e.preventDefault();
            const card = commentsCard;
            if (pendingTaskRequests.has(card)) return;
            const taskId = card.dataset.taskId;
            const draft = commentInput.value;
            commentDrafts.set(taskId, draft);
            commentError.classList.add('d-none');
            pendingTaskRequests.add(card);
            syncCommentControls(card);
            try {
                const task = await postTaskForm(card, 'comentar', { comentario: draft }, 'No se pudo guardar el comentario');
                commentDrafts.delete(taskId);
                if (commentsCard === card) commentInput.value = '';
                syncTaskLogs(card, task);
            } catch (error) {
                if (commentsCard === card && !commentsModal.classList.contains('d-none')) {
                    commentError.textContent = error.message;
                    commentError.classList.remove('d-none');
                } else {
                    showLaukiToast(error.message, 'error', { plainText: true });
                }
            } finally {
                pendingTaskRequests.delete(card);
                syncCommentControls(card);
            }
        });

        function rejectCardMove(card, errorMsg) {
            card.classList.remove('task-card--rejected');
            void card.offsetWidth;
            card.classList.add('task-card--rejected');
            showLaukiToast(errorMsg, 'error', { plainText: true });
        }

        function applyCardStatusStyle(card, newStatus) {
            card.classList.remove('task-card--progreso', 'task-card--supervision', 'task-card--completada', 'task-card--bloqueada');
            if (newStatus === 'EN_PROGRESO') card.classList.add('task-card--progreso');
            if (newStatus === 'EN_SUPERVISION') card.classList.add('task-card--supervision');
            if (newStatus === 'COMPLETADA') card.classList.add('task-card--completada');
            if (newStatus === 'BLOQUEADA') card.classList.add('task-card--bloqueada');
            else card.querySelector('.task-card__block-reason')?.remove();
            card.setAttribute('data-task-status', newStatus);
        }

        if (boardSection.dataset.boardReadonly !== 'true') {
            document.querySelectorAll('.task-card').forEach(card => {
                card.addEventListener('dragstart', () => {
                    draggedCard = card;
                    card.classList.add('task-card--dragging');
                });
                card.addEventListener('dragend', () => {
                    draggedCard = null;
                    card.classList.remove('task-card--dragging');
                    document.querySelectorAll('.kanban__column').forEach(col => col.classList.remove('kanban__column--over'));
                });
            });

            const columns = [...boardSection.querySelectorAll('.kanban__column[data-column-status]')];
            columns.forEach(col => {
                col.addEventListener('dragover', (e) => {
                    e.preventDefault();
                    col.classList.add('kanban__column--over');
                });

                col.addEventListener('dragleave', () => {
                    col.classList.remove('kanban__column--over');
                });

                col.addEventListener('drop', async (e) => {
                    e.preventDefault();
                    col.classList.remove('kanban__column--over');
                    const card = draggedCard;
                    if (!card || pendingTaskRequests.has(card)) return;

                    const currentStatus = card.getAttribute('data-task-status');
                    const targetStatus = col.getAttribute('data-column-status');
                    if (currentStatus === targetStatus) return;

                    const hasResponsable = card.getAttribute('data-has-responsable') === 'true';

                    if (!hasResponsable) {
                        rejectCardMove(card, 'Debes asignar un responsable antes de mover la tarea');
                        return;
                    }

                    if (targetStatus === 'BLOQUEADA') {
                        pendingBlockCard = card;
                        const blockModal = document.getElementById('modal-motivo-bloqueo');
                        const blockIdInput = document.getElementById('bloqueo-tarea-id');
                        if (blockIdInput) blockIdInput.value = card.getAttribute('data-task-id') || '';
                        if (blockModal) blockModal.classList.remove('d-none');
                        return;
                    }

                    if (!baseTaskUrl) {
                        col.querySelector('.kanban__cards')?.appendChild(card);
                        applyCardStatusStyle(card, targetStatus);
                        updateKanbanCounts();
                        return;
                    }

                    pendingTaskRequests.add(card);
                    syncCommentControls(card);
                    try {
                        const task = await postTaskForm(card, 'mover', { estado: targetStatus }, 'No se pudo guardar el cambio de estado');
                        const confirmedColumn = columns.find(column => column.dataset.columnStatus === task.estado);
                        const list = confirmedColumn?.querySelector('.kanban__cards');
                        if (!list) throw new Error('El servidor devolvió un estado de tarea no válido');
                        syncTaskLogs(card, task);
                        list.appendChild(card);
                        applyCardStatusStyle(card, task.estado);
                        updateKanbanCounts();
                    } catch (error) {
                        rejectCardMove(card, error.message);
                    } finally {
                        pendingTaskRequests.delete(card);
                        syncCommentControls(card);
                    }
                });
            });
        }

        // Envío en vista previa estática del modal de motivo de bloqueo
        const blockForm = document.getElementById('form-motivo-bloqueo');
        blockForm?.addEventListener('submit', (e) => {
            if (window.location.protocol === 'file:' && pendingBlockCard) {
                e.preventDefault();
                const motivo = document.getElementById('bloqueo-motivo-texto').value.trim();
                if (!motivo) return;
                const blockedCol = document.querySelector('.kanban__column[data-column-status="BLOQUEADA"] .kanban__cards');
                blockedCol?.appendChild(pendingBlockCard);
                applyCardStatusStyle(pendingBlockCard, 'BLOQUEADA');
                updateKanbanCounts();
                pendingBlockCard = null;
                closeAllModals();
            }
        });
    }

    /* 10. EDICIÓN EN LÍNEA DE ROLES EN MI EQUIPO (estudiante/equipo.html) */
    const roleClassMap = {
        GESTOR: 'role-badge--gestor',
        ANALISTA: 'role-badge--analista',
        DESARROLLADOR: 'role-badge--desarrollador',
        COLABORADOR: 'role-badge--colaborador'
    };

    document.addEventListener('click', (e) => {
        const editBtn = e.target.closest('[data-team-edit-btn]');
        if (editBtn) {
            document.querySelectorAll('.team-member-card').forEach(otherCard => {
                otherCard.querySelector('[data-team-view]')?.classList.remove('d-none');
                otherCard.querySelector('[data-team-edit-form]')?.classList.add('d-none');
            });

            const card = editBtn.closest('.team-member-card');
            if (!card) return;
            card.querySelector('[data-team-view]')?.classList.add('d-none');
            card.querySelector('[data-team-edit-form]')?.classList.remove('d-none');
            return;
        }

        const cancelBtn = e.target.closest('[data-team-cancel-btn]');
        if (cancelBtn) {
            const card = cancelBtn.closest('.team-member-card');
            if (!card) return;
            card.querySelector('[data-team-edit-form]')?.classList.add('d-none');
            card.querySelector('[data-team-view]')?.classList.remove('d-none');
        }
    });

    document.addEventListener('submit', (e) => {
        const form = e.target.closest('[data-team-edit-form]');
        if (!form) return;

        // En vista previa VS Code (sin backend) actualiza la píldora y su color al instante
        const actionAttr = form.getAttribute('action');
        if (!actionAttr || actionAttr === '#') {
            e.preventDefault();
            const card = form.closest('.team-member-card');
            const select = form.querySelector('select[name="rol"]');
            const badge = card?.querySelector('.role-badge');
            if (badge && select) {
                const newRole = select.value;
                badge.textContent = newRole;
                badge.className = 'role-badge ' + (roleClassMap[newRole] || '');
            }
            form.classList.add('d-none');
            card?.querySelector('[data-team-view]')?.classList.remove('d-none');
        }
    });

    /* 11. GESTIÓN DE FASES DEL RETO (estudiante/fases.html) */
    document.addEventListener('click', (e) => {
        const deleteBtn = e.target.closest('[data-phase-delete-btn]');
        if (!deleteBtn) return;

        const card = deleteBtn.closest('.phase-card');
        if (!card) return;

        const activeTasks = parseInt(card.getAttribute('data-active-tasks') || '0', 10);
        if (activeTasks > 0) {
            e.preventDefault();
            const blockedModal = document.getElementById('modal-fase-bloqueada');
            if (blockedModal) blockedModal.classList.remove('d-none');
            return;
        }

        // En vista previa VS Code (sin backend) elimina la tarjeta con 0 tareas al instante
        const form = deleteBtn.closest('form');
        const actionAttr = form?.getAttribute('action');
        if (!actionAttr || actionAttr === '#') {
            e.preventDefault();
            card.remove();
        }
    });

    const newPhaseForm = document.getElementById('form-nueva-fase');
    newPhaseForm?.addEventListener('submit', (e) => {
        const actionAttr = newPhaseForm.getAttribute('action');
        if (!actionAttr || actionAttr === '#') {
            e.preventDefault();
            const nombre = document.getElementById('nueva-fase-nombre')?.value.trim();
            const orden = parseInt(document.getElementById('nueva-fase-orden')?.value || '0', 10);
            const list = document.querySelector('.phases-list');
            if (nombre && orden > 0 && list) {
                const padded = orden < 10 ? `0${orden}` : `${orden}`;
                const article = document.createElement('article');
                article.className = 'phase-card';
                article.setAttribute('data-active-tasks', '0');
                article.innerHTML = `
                    <a class="phase-card__link" href="./tablero.html?faseId=${orden}">
                        <span class="phase-card__number">${padded}</span>
                        <div>
                            <h2 class="phase-card__title">${orden}. ${nombre}</h2>
                            <p class="phase-card__count">0 TAREAS ACTIVAS</p>
                        </div>
                    </a>
                    <form action="#" method="post" class="m-0">
                        <button type="submit" class="phase-delete-btn" data-phase-delete-btn title="Eliminar fase" aria-label="Eliminar fase">
                            <i class="bi bi-trash"></i>
                        </button>
                    </form>
                `;
                list.appendChild(article);
            }
            closeAllModals();
        }
    });

    document.querySelectorAll('[data-toggle-password]').forEach(btn => {
        btn.addEventListener('click', () => {
            const targetId = btn.getAttribute('data-toggle-password');
            const input = targetId ? document.getElementById(targetId) : null;
            if (!input) return;
            const isPassword = input.getAttribute('type') === 'password';
            input.setAttribute('type', isPassword ? 'text' : 'password');
            const icon = btn.querySelector('i');
            if (icon) {
                icon.className = isPassword ? 'bi bi-eye' : 'bi bi-eye-slash';
            }
        });
    });

    const formCambiarContrasena = document.getElementById('form-cambiar-contrasena');
    if (formCambiarContrasena) {
        const errorBox = document.getElementById('cambiar-contrasena-error');
        const errorTexto = document.getElementById('cambiar-contrasena-error-texto');
        const submitBtn = document.getElementById('btn-submit-cambiar-contrasena');

        function mostrarErrorContrasena(mensaje) {
            if (!errorBox || !errorTexto) return;
            errorTexto.textContent = mensaje;
            errorBox.classList.remove('d-none');
            errorBox.classList.add('d-flex');
        }

        function limpiarErrorContrasena() {
            if (!errorBox) return;
            errorBox.classList.add('d-none');
            errorBox.classList.remove('d-flex');
        }

        formCambiarContrasena.addEventListener('submit', async (e) => {
            e.preventDefault();
            limpiarErrorContrasena();

            const actual = document.getElementById('perfil-contrasena-actual')?.value || '';
            const nueva = document.getElementById('perfil-nueva-contrasena')?.value || '';
            const confirmar = document.getElementById('perfil-confirmar-contrasena')?.value || '';

            if (!actual.trim() || !nueva.trim() || !confirmar.trim()) {
                mostrarErrorContrasena('Debes completar todos los campos.');
                return;
            }
            if (nueva !== confirmar) {
                mostrarErrorContrasena('Las nuevas contraseñas no coinciden.');
                return;
            }
            if (nueva.length < 6) {
                mostrarErrorContrasena('La nueva contraseña debe tener al menos 6 caracteres.');
                return;
            }

            const csrfToken = formCambiarContrasena.querySelector('input[name="_csrf"]')?.value;
            const headers = { 'Content-Type': 'application/x-www-form-urlencoded' };
            if (csrfToken) {
                headers['X-CSRF-TOKEN'] = csrfToken;
            }

            if (submitBtn) submitBtn.disabled = true;
            try {
                const body = new URLSearchParams({
                    contrasenaActual: actual,
                    nuevaContrasena: nueva,
                    confirmarContrasena: confirmar
                });
                const response = await fetch(formCambiarContrasena.action, {
                    method: 'POST',
                    headers,
                    body
                });
                const data = await response.json().catch(() => null);
                if (!response.ok || !data?.ok) {
                    mostrarErrorContrasena(data?.error || 'No se pudo actualizar la contraseña.');
                    return;
                }
                closeAllModals();
                showLaukiToast(data.mensaje || 'Contraseña actualizada correctamente.', 'success');
            } catch {
                mostrarErrorContrasena('No se pudo conectar con el servidor.');
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });
    }

    const formCambiarFoto = document.getElementById('form-cambiar-foto');
    if (formCambiarFoto) {
        const inputFoto = document.getElementById('input-foto-perfil');
        const previewFoto = document.getElementById('preview-foto-perfil');
        const labelArchivo = document.getElementById('nombre-archivo-foto');
        const errorBox = document.getElementById('cambiar-foto-error');
        const errorTexto = document.getElementById('cambiar-foto-error-texto');
        const submitBtn = document.getElementById('btn-submit-cambiar-foto');
        const eliminarBtn = document.getElementById('btn-eliminar-foto-perfil');
        const tiposPermitidos = ['image/jpeg', 'image/png', 'image/webp'];
        const maxBytes = 2 * 1024 * 1024;
        let previewObjectUrl = null;

        function mostrarErrorFoto(mensaje) {
            if (!errorBox || !errorTexto) return;
            errorTexto.textContent = mensaje;
            errorBox.classList.remove('d-none');
            errorBox.classList.add('d-flex');
        }

        function limpiarErrorFoto() {
            if (!errorBox) return;
            errorBox.classList.add('d-none');
            errorBox.classList.remove('d-flex');
        }

        function sincronizarAvataresEnPagina(usuarioId, fotoUrl) {
            if (usuarioId == null) return;
            const idStr = String(usuarioId);
            document.querySelectorAll(`[data-avatar-user-id="${idStr}"]`).forEach(el => {
                const initials = el.getAttribute('data-avatar-initials') || formCambiarFoto.dataset.currentInitials || '';
                renderAvatarContent(el, fotoUrl || '', initials);
            });
            ['nueva-tarea-responsable', 'edit-tarea-responsable'].forEach(selectId => {
                const selectEl = document.getElementById(selectId);
                if (!selectEl) return;
                Array.from(selectEl.options).forEach(opt => {
                    if (opt.value === idStr) {
                        if (fotoUrl) {
                            opt.setAttribute('data-foto-url', fotoUrl);
                        } else {
                            opt.removeAttribute('data-foto-url');
                        }
                    }
                });
                updateResponsablePreview(selectEl);
            });
        }

        inputFoto?.addEventListener('change', () => {
            limpiarErrorFoto();
            const file = inputFoto.files?.[0];
            if (!file) return;

            if (!tiposPermitidos.includes(file.type)) {
                mostrarErrorFoto('Formato no admitido. Usa JPG, PNG o WEBP.');
                inputFoto.value = '';
                return;
            }
            if (file.size > maxBytes) {
                mostrarErrorFoto('La imagen no puede superar los 2 MB.');
                inputFoto.value = '';
                return;
            }

            if (previewObjectUrl) {
                URL.revokeObjectURL(previewObjectUrl);
            }
            previewObjectUrl = URL.createObjectURL(file);
            renderAvatarContent(previewFoto, previewObjectUrl, formCambiarFoto.dataset.currentInitials || '');
            if (labelArchivo) {
                labelArchivo.textContent = file.name;
            }
        });

        formCambiarFoto.addEventListener('submit', async (e) => {
            e.preventDefault();
            limpiarErrorFoto();

            const file = inputFoto?.files?.[0];
            if (!file) {
                mostrarErrorFoto('Selecciona una imagen antes de guardar.');
                return;
            }

            const csrfToken = formCambiarFoto.querySelector('input[name="_csrf"]')?.value;
            const headers = {};
            if (csrfToken) headers['X-CSRF-TOKEN'] = csrfToken;

            const formData = new FormData();
            formData.append('foto', file);

            if (submitBtn) submitBtn.disabled = true;
            try {
                const response = await fetch(formCambiarFoto.action, {
                    method: 'POST',
                    headers,
                    body: formData
                });
                const data = await response.json().catch(() => null);
                if (!response.ok || !data?.ok) {
                    mostrarErrorFoto(data?.error || 'No se pudo actualizar la foto de perfil.');
                    return;
                }
                formCambiarFoto.dataset.currentFotoUrl = data.fotoUrl || '';
                eliminarBtn?.classList.remove('d-none');
                sincronizarAvataresEnPagina(data.usuarioId, data.fotoUrl);
                closeAllModals();
                showLaukiToast(data.mensaje || 'Foto de perfil actualizada correctamente.', 'success');
            } catch {
                mostrarErrorFoto('No se pudo conectar con el servidor.');
            } finally {
                if (submitBtn) submitBtn.disabled = false;
            }
        });

        eliminarBtn?.addEventListener('click', async () => {
            limpiarErrorFoto();
            const deleteUrl = formCambiarFoto.dataset.deleteUrl;
            if (!deleteUrl) return;

            const csrfToken = formCambiarFoto.querySelector('input[name="_csrf"]')?.value;
            const headers = {};
            if (csrfToken) headers['X-CSRF-TOKEN'] = csrfToken;

            eliminarBtn.disabled = true;
            try {
                const response = await fetch(deleteUrl, {
                    method: 'POST',
                    headers
                });
                const data = await response.json().catch(() => null);
                if (!response.ok || !data?.ok) {
                    mostrarErrorFoto(data?.error || 'No se pudo eliminar la foto de perfil.');
                    return;
                }
                formCambiarFoto.dataset.currentFotoUrl = '';
                eliminarBtn.classList.add('d-none');
                sincronizarAvataresEnPagina(data.usuarioId, null);
                closeAllModals();
                showLaukiToast(data.mensaje || 'Foto de perfil eliminada.', 'success');
            } catch {
                mostrarErrorFoto('No se pudo conectar con el servidor.');
            } finally {
                eliminarBtn.disabled = false;
            }
        });
    }

    function initAdminCursos() {
        const tbody = document.getElementById('tabla-cursos-body');
        if (!tbody) return;

        let estadoActivo = 'true';
        const input = document.getElementById('filtro-curso-input');
        const tabActivo = document.getElementById('tab-estado-activo');
        const tabInactivo = document.getElementById('tab-estado-inactivo');

        function normalizarNombre(texto) {
            return (texto || '')
                .normalize('NFD')
                .replace(/[\u0300-\u036f]/g, '')
                .replace(/[^a-zA-Z]/g, '')
                .toLowerCase();
        }

        function ordenarFilas() {
            const rows = Array.from(tbody.querySelectorAll('.curso-row'));
            rows.sort((a, b) => {
                const activoA = (a.getAttribute('data-activo') || 'true').toLowerCase() === 'true';
                const activoB = (b.getAttribute('data-activo') || 'true').toLowerCase() === 'true';
                if (activoA !== activoB) {
                    return activoA ? -1 : 1;
                }

                const nombreA = a.getAttribute('data-nombre') || '';
                const nombreB = b.getAttribute('data-nombre') || '';
                const cmpLimpio = normalizarNombre(nombreA).localeCompare(normalizarNombre(nombreB), 'es');
                if (cmpLimpio !== 0) {
                    return cmpLimpio;
                }

                const periodoA = a.getAttribute('data-periodo') || '';
                const periodoB = b.getAttribute('data-periodo') || '';
                if (!activoA) {
                    const cmpPeriodo = periodoB.localeCompare(periodoA);
                    if (cmpPeriodo !== 0) {
                        return cmpPeriodo;
                    }
                }

                return nombreA.localeCompare(nombreB, 'es', { sensitivity: 'base' });
            });

            rows.forEach(row => tbody.appendChild(row));
        }

        ordenarFilas();

        function aplicarFiltro() {
            const query = (input ? input.value : '').toLowerCase().trim();
            document.querySelectorAll('.curso-row').forEach(row => {
                const nombre = (row.getAttribute('data-nombre') || '').toLowerCase();
                const periodo = (row.getAttribute('data-periodo') || '').toLowerCase();
                const activo = (row.getAttribute('data-activo') || 'true').toLowerCase();

                const coincideEstado = activo === estadoActivo;
                const coincideTexto = !query || nombre.includes(query) || periodo.includes(query);
                row.classList.toggle('d-none', !(coincideEstado && coincideTexto));
            });
        }

        function cambiarEstado(estado) {
            estadoActivo = estado;
            if (estado === 'true') {
                tabActivo?.classList.add('active');
                tabInactivo?.classList.remove('active');
            } else {
                tabInactivo?.classList.add('active');
                tabActivo?.classList.remove('active');
            }
            aplicarFiltro();
        }

        tabActivo?.addEventListener('click', () => cambiarEstado('true'));
        tabInactivo?.addEventListener('click', () => cambiarEstado('false'));
        input?.addEventListener('input', aplicarFiltro);

        const STORAGE_TAB_KEY = 'lauki_cursos_tab_activo';
        const tabPendiente = sessionStorage.getItem(STORAGE_TAB_KEY);
        if (tabPendiente === 'true' || tabPendiente === 'false') {
            sessionStorage.removeItem(STORAGE_TAB_KEY);
            cambiarEstado(tabPendiente);
        } else {
            cambiarEstado('true');
        }

        ['modal-nuevo-curso', 'modal-editar-curso'].forEach(modalId => {
            const form = document.querySelector(`#${modalId} form`);
            form?.addEventListener('submit', () => {
                sessionStorage.setItem(STORAGE_TAB_KEY, estadoActivo);
            });
        });

        const modalEliminarCurso = document.getElementById('modal-eliminar-curso');
        const formEliminarCurso = document.getElementById('form-eliminar-curso');
        const pasoEliminar1 = document.getElementById('eliminar-curso-paso-1');
        const pasoEliminar2 = document.getElementById('eliminar-curso-paso-2');
        const btnEliminarSiguiente = document.getElementById('btn-eliminar-curso-siguiente');
        const btnEliminarVolver = document.getElementById('btn-eliminar-curso-volver');
        const checkConfirmarEliminar = document.getElementById('confirmar-eliminacion-curso-check');
        const btnEliminarConfirmar = document.getElementById('btn-eliminar-curso-confirmar');

        function resetearModalEliminarCurso() {
            pasoEliminar1?.classList.remove('d-none');
            pasoEliminar2?.classList.add('d-none');
            if (checkConfirmarEliminar) checkConfirmarEliminar.checked = false;
            if (btnEliminarConfirmar) btnEliminarConfirmar.disabled = true;
        }

        document.querySelectorAll('[data-modal-open="modal-eliminar-curso"]').forEach(btn => {
            btn.addEventListener('click', () => {
                const id = btn.getAttribute('data-curso-id') || '';
                const nombre = btn.getAttribute('data-curso-nombre') || '';
                const periodo = btn.getAttribute('data-curso-periodo') || '';
                const etiqueta = nombre + (periodo ? ` (${periodo})` : '');

                const idInput = document.getElementById('eliminar-curso-id');
                if (idInput) idInput.value = id;

                const nombreTxt = document.getElementById('eliminar-curso-nombre');
                if (nombreTxt) nombreTxt.textContent = etiqueta;

                const nombreConfirmTxt = document.getElementById('eliminar-curso-nombre-confirm');
                if (nombreConfirmTxt) nombreConfirmTxt.textContent = etiqueta;

                resetearModalEliminarCurso();
            });
        });

        btnEliminarSiguiente?.addEventListener('click', () => {
            pasoEliminar1?.classList.add('d-none');
            pasoEliminar2?.classList.remove('d-none');
            if (checkConfirmarEliminar) checkConfirmarEliminar.checked = false;
            if (btnEliminarConfirmar) btnEliminarConfirmar.disabled = true;
        });

        btnEliminarVolver?.addEventListener('click', resetearModalEliminarCurso);

        if (checkConfirmarEliminar && btnEliminarConfirmar) {
            checkConfirmarEliminar.addEventListener('change', () => {
                btnEliminarConfirmar.disabled = !checkConfirmarEliminar.checked;
            });
        }

        formEliminarCurso?.addEventListener('submit', (e) => {
            const enPaso2 = pasoEliminar2 && !pasoEliminar2.classList.contains('d-none');
            const confirmado = checkConfirmarEliminar && checkConfirmarEliminar.checked;
            if (!enPaso2 || !confirmado) {
                e.preventDefault();
                return;
            }
            sessionStorage.setItem(STORAGE_TAB_KEY, estadoActivo);
        });

        if (modalEliminarCurso) {
            modalEliminarCurso.querySelectorAll('[data-modal-close]').forEach(btn => {
                btn.addEventListener('click', resetearModalEliminarCurso);
            });
            modalEliminarCurso.addEventListener('click', (e) => {
                if (e.target === modalEliminarCurso) {
                    resetearModalEliminarCurso();
                }
            });
        }

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                resetearModalEliminarCurso();
            }
        });

        function formatearNombreCursoValor(valor) {
            const limpio = (valor || '').trim().replace(/\s+/g, ' ');
            if (!limpio) return '';
            const match = limpio.match(/^(\d+)\s*(?:[º°.]\s*|[oO]\s+|\s+)(.+)$/);
            if (match) {
                return `${match[1]}º ${match[2].trim().replace(/\s+/g, ' ').toLocaleUpperCase('es-ES')}`;
            }
            return limpio.toLocaleUpperCase('es-ES');
        }

        ['nombre-curso', 'edit-curso-nombre'].forEach(inputId => {
            const field = document.getElementById(inputId);
            if (!field) return;
            field.addEventListener('blur', () => {
                field.value = formatearNombreCursoValor(field.value);
            });
            const form = field.closest('form');
            form?.addEventListener('submit', () => {
                field.value = formatearNombreCursoValor(field.value);
            });
        });
    }

    function initAdminUsuarios() {
        const tbody = document.getElementById('tabla-usuarios-body');
        if (!tbody) return;

        const STORAGE_ROL_KEY = 'lauki_usuarios_tab_rol';
        const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
        const MIN_PASSWORD_LEN = 5;
        let rolActivo = 'ESTUDIANTE';

        const filtroInput = document.getElementById('filtro-usuario-input');
        const tabEstudiante = document.getElementById('tab-rol-estudiante');
        const tabAdmin = document.getElementById('tab-rol-admin');
        const btnNuevoText = document.getElementById('btn-nuevo-usuario-text');
        const thColumnaNombre = document.getElementById('th-columna-nombre');

        const modalTitulo = document.getElementById('modal-alumno-title');
        const rolHidden = document.getElementById('nuevo-usuario-rol');
        const cursoWrapper = document.getElementById('nuevo-usuario-curso-wrapper');
        const cursoSelect = document.getElementById('alumno-curso');
        const nombreNuevoInput = document.getElementById('alumno-nombre');
        const emailInput = document.getElementById('alumno-email');
        const passwordNuevoInput = document.getElementById('alumno-password');

        const formNuevoUsuario = document.getElementById('form-nuevo-usuario');
        const formEditarUsuario = document.getElementById('form-editar-usuario');
        const formEliminarUsuario = document.getElementById('form-eliminar-usuario');
        const noAutofillInputs = document.querySelectorAll('[data-no-autofill]');

        function activarNoAutofill() {
            noAutofillInputs.forEach(field => {
                field.setAttribute('readonly', 'readonly');
            });
        }

        noAutofillInputs.forEach(field => {
            const habilitar = () => field.removeAttribute('readonly');
            field.addEventListener('pointerdown', habilitar);
            field.addEventListener('focus', habilitar);
        });

        function mostrarErrorCampo(inputEl, errorId, mensaje) {
            const errorEl = document.getElementById(errorId);
            inputEl?.classList.add('is-field-invalid');
            if (errorEl) {
                errorEl.textContent = mensaje;
                errorEl.classList.remove('d-none');
            }
        }

        function limpiarErrorCampo(inputEl, errorId) {
            const errorEl = document.getElementById(errorId);
            inputEl?.classList.remove('is-field-invalid');
            if (errorEl) {
                errorEl.textContent = '';
                errorEl.classList.add('d-none');
            }
        }

        function limpiarErroresFormulario(pares) {
            pares.forEach(par => limpiarErrorCampo(par.input, par.errorId));
        }

        const camposNuevo = [
            { input: nombreNuevoInput, errorId: 'alumno-nombre-error' },
            { input: emailInput, errorId: 'alumno-email-error' },
            { input: passwordNuevoInput, errorId: 'alumno-password-error' }
        ];

        const editNombreInput = document.getElementById('edit-usuario-nombre');
        const editCorreoInput = document.getElementById('edit-usuario-correo');
        const editPasswordInput = document.getElementById('edit-usuario-password');

        const camposEditar = [
            { input: editNombreInput, errorId: 'edit-usuario-nombre-error' },
            { input: editCorreoInput, errorId: 'edit-usuario-correo-error' },
            { input: editPasswordInput, errorId: 'edit-usuario-password-error' }
        ];

        camposNuevo.concat(camposEditar).forEach(par => {
            par.input?.addEventListener('input', () => limpiarErrorCampo(par.input, par.errorId));
        });

        function aplicarFiltro() {
            const query = (filtroInput ? filtroInput.value : '').toLowerCase().trim();
            const rows = document.querySelectorAll('.usuario-row');
            const emptyEl = document.getElementById('usuarios-empty-state');
            let visibles = 0;

            rows.forEach(row => {
                const nombre = (row.getAttribute('data-nombre') || '').toLowerCase();
                const correo = (row.getAttribute('data-correo') || '').toLowerCase();
                const rol = (row.getAttribute('data-rol') || '').toUpperCase();

                const coincideRol = rol === rolActivo;
                const coincideTexto = !query || nombre.includes(query) || correo.includes(query);

                if (coincideRol && coincideTexto) {
                    row.classList.remove('d-none');
                    visibles++;
                } else {
                    row.classList.add('d-none');
                }
            });

            if (emptyEl) {
                emptyEl.classList.toggle('d-none', visibles > 0);
            }
        }

        function cambiarRol(rol) {
            rolActivo = rol;
            if (rol === 'ESTUDIANTE') {
                tabEstudiante?.classList.add('active');
                tabAdmin?.classList.remove('active');
                if (btnNuevoText) btnNuevoText.textContent = 'Nuevo Alumno';
                if (thColumnaNombre) thColumnaNombre.textContent = 'Alumno';
                if (modalTitulo) modalTitulo.textContent = 'Nuevo Alumno';
                if (rolHidden) rolHidden.value = 'ESTUDIANTE';
                cursoWrapper?.classList.remove('d-none');
                if (cursoSelect) cursoSelect.disabled = false;
                if (nombreNuevoInput) nombreNuevoInput.placeholder = 'Ej. Marta Ruiz';
                if (emailInput) emailInput.placeholder = 'alumno@correo.com';
            } else {
                tabAdmin?.classList.add('active');
                tabEstudiante?.classList.remove('active');
                if (btnNuevoText) btnNuevoText.textContent = 'Nuevo Administrador';
                if (thColumnaNombre) thColumnaNombre.textContent = 'Administrador';
                if (modalTitulo) modalTitulo.textContent = 'Nuevo Administrador';
                if (rolHidden) rolHidden.value = 'ADMINISTRADOR';
                cursoWrapper?.classList.add('d-none');
                if (cursoSelect) {
                    cursoSelect.value = '';
                    cursoSelect.disabled = true;
                }
                if (nombreNuevoInput) nombreNuevoInput.placeholder = 'Ej. Carlos Gómez';
                if (emailInput) emailInput.placeholder = 'admin@correo.com';
            }
            aplicarFiltro();
        }

        tabEstudiante?.addEventListener('click', () => cambiarRol('ESTUDIANTE'));
        tabAdmin?.addEventListener('click', () => cambiarRol('ADMINISTRADOR'));
        filtroInput?.addEventListener('input', aplicarFiltro);

        const rolPendiente = sessionStorage.getItem(STORAGE_ROL_KEY);
        if (rolPendiente === 'ADMINISTRADOR' || rolPendiente === 'ESTUDIANTE') {
            sessionStorage.removeItem(STORAGE_ROL_KEY);
            cambiarRol(rolPendiente);
        } else {
            cambiarRol('ESTUDIANTE');
        }

        const btnNuevoUsuarioHeader = document.getElementById('btn-nuevo-usuario-header');
        btnNuevoUsuarioHeader?.addEventListener('click', () => {
            limpiarErroresFormulario(camposNuevo);
            activarNoAutofill();
        });

        formNuevoUsuario?.addEventListener('submit', (e) => {
            limpiarErroresFormulario(camposNuevo);
            let valido = true;

            const nombreVal = (nombreNuevoInput ? nombreNuevoInput.value : '').trim();
            const correoVal = (emailInput ? emailInput.value : '').trim();
            const passVal = passwordNuevoInput ? passwordNuevoInput.value : '';

            if (!nombreVal) {
                mostrarErrorCampo(nombreNuevoInput, 'alumno-nombre-error', 'Introduce el nombre del usuario.');
                valido = false;
            }
            if (!EMAIL_REGEX.test(correoVal)) {
                mostrarErrorCampo(emailInput, 'alumno-email-error', 'Introduce un correo electrónico válido (ej. usuario@dominio.com).');
                valido = false;
            }
            if (passVal.length < MIN_PASSWORD_LEN) {
                mostrarErrorCampo(passwordNuevoInput, 'alumno-password-error', `La contraseña debe tener al menos ${MIN_PASSWORD_LEN} caracteres.`);
                valido = false;
            }

            if (!valido) {
                e.preventDefault();
                return;
            }
            if (emailInput) emailInput.value = correoVal;
            sessionStorage.setItem(STORAGE_ROL_KEY, rolActivo);
        });

        formEditarUsuario?.addEventListener('submit', (e) => {
            limpiarErroresFormulario(camposEditar);
            let valido = true;

            const nombreVal = (editNombreInput ? editNombreInput.value : '').trim();
            const correoVal = (editCorreoInput ? editCorreoInput.value : '').trim();
            const passVal = editPasswordInput ? editPasswordInput.value : '';

            if (!nombreVal) {
                mostrarErrorCampo(editNombreInput, 'edit-usuario-nombre-error', 'Introduce el nombre del usuario.');
                valido = false;
            }
            if (!EMAIL_REGEX.test(correoVal)) {
                mostrarErrorCampo(editCorreoInput, 'edit-usuario-correo-error', 'Introduce un correo electrónico válido (ej. usuario@dominio.com).');
                valido = false;
            }
            if (passVal.length > 0 && passVal.length < MIN_PASSWORD_LEN) {
                mostrarErrorCampo(editPasswordInput, 'edit-usuario-password-error', `La contraseña debe tener al menos ${MIN_PASSWORD_LEN} caracteres.`);
                valido = false;
            }

            if (!valido) {
                e.preventDefault();
                return;
            }
            if (editCorreoInput) editCorreoInput.value = correoVal;
            sessionStorage.setItem(STORAGE_ROL_KEY, rolActivo);
        });

        formEliminarUsuario?.addEventListener('submit', () => {
            sessionStorage.setItem(STORAGE_ROL_KEY, rolActivo);
        });

        document.querySelectorAll('[data-modal-open="modal-editar-usuario"]').forEach(btn => {
            btn.addEventListener('click', () => {
                const idInput = document.getElementById('edit-usuario-id');
                const editCursoWrapper = document.getElementById('edit-usuario-curso-wrapper');
                const cursoInput = document.getElementById('edit-usuario-curso');
                const rolInput = document.getElementById('edit-usuario-rol');
                const activoInput = document.getElementById('edit-usuario-activo');
                const editModalTitulo = document.getElementById('modal-editar-usuario-title');

                const rol = btn.getAttribute('data-usuario-rol') || 'ESTUDIANTE';

                limpiarErroresFormulario(camposEditar);
                activarNoAutofill();

                if (idInput) idInput.value = btn.getAttribute('data-usuario-id') || '';
                if (editNombreInput) editNombreInput.value = btn.getAttribute('data-usuario-nombre') || '';
                if (editCorreoInput) editCorreoInput.value = btn.getAttribute('data-usuario-correo') || '';
                if (editPasswordInput) editPasswordInput.value = '';
                if (rolInput) rolInput.value = rol;
                if (activoInput) {
                    activoInput.value = btn.getAttribute('data-usuario-activo') || 'true';
                    activoInput.dispatchEvent(new Event('change'));
                }

                if (rol === 'ADMINISTRADOR') {
                    if (editModalTitulo) editModalTitulo.textContent = 'Editar Administrador';
                    editCursoWrapper?.classList.add('d-none');
                    if (cursoInput) {
                        cursoInput.value = '';
                        cursoInput.disabled = true;
                        cursoInput.dispatchEvent(new Event('change'));
                    }
                } else {
                    if (editModalTitulo) editModalTitulo.textContent = 'Editar Alumno';
                    editCursoWrapper?.classList.remove('d-none');
                    if (cursoInput) {
                        cursoInput.disabled = false;
                        cursoInput.value = btn.getAttribute('data-usuario-curso-id') || '';
                        cursoInput.dispatchEvent(new Event('change'));
                    }
                }
            });
        });

        document.querySelectorAll('[data-modal-close]').forEach(btn => {
            btn.addEventListener('click', () => {
                limpiarErroresFormulario(camposNuevo);
                limpiarErroresFormulario(camposEditar);
                activarNoAutofill();
            });
        });

        document.querySelectorAll('[data-modal-open="modal-eliminar-usuario"]').forEach(btn => {
            btn.addEventListener('click', () => {
                const id = btn.getAttribute('data-usuario-id') || '';
                const nombre = btn.getAttribute('data-usuario-nombre') || '';
                const correo = btn.getAttribute('data-usuario-correo') || '';

                const idInput = document.getElementById('eliminar-usuario-id');
                if (idInput) idInput.value = id;

                const nombreTxt = document.getElementById('eliminar-usuario-nombre');
                if (nombreTxt) {
                    nombreTxt.textContent = nombre + (correo ? ` (${correo})` : '');
                }
            });
        });
    }

    function initAdminRetos() {
        const retosList = document.querySelector('.courses-retos-list');
        if (!retosList) return;

        const STORAGE_OPEN_KEY = 'lauki_retos_abiertos';
        const STORAGE_SCROLL_KEY = 'lauki_retos_scroll_pos';

        function guardarAcordeonesAbiertos(extraTargetId) {
            const abiertos = [];
            document.querySelectorAll('.courses-retos-list .collapse.show').forEach(el => {
                if (el.id) abiertos.push(`#${el.id}`);
            });
            if (extraTargetId && !abiertos.includes(extraTargetId)) {
                abiertos.push(extraTargetId);
            }
            sessionStorage.setItem(STORAGE_OPEN_KEY, JSON.stringify(abiertos));
            sessionStorage.setItem(STORAGE_SCROLL_KEY, String(window.scrollY));
        }

        const rawAbiertos = sessionStorage.getItem(STORAGE_OPEN_KEY);
        if (rawAbiertos) {
            sessionStorage.removeItem(STORAGE_OPEN_KEY);
            try {
                const ids = JSON.parse(rawAbiertos);
                if (Array.isArray(ids)) {
                    ids.forEach(selector => {
                        const collapseEl = document.querySelector(selector);
                        const header = document.querySelector(`[data-bs-target="${selector}"]`);
                        const chevron = header ? header.querySelector('.course-accordion-chevron') : null;
                        if (collapseEl) {
                            collapseEl.classList.add('show');
                            if (header) header.setAttribute('aria-expanded', 'true');
                            if (chevron) chevron.style.transform = 'rotate(90deg)';
                        }
                    });
                }
            } catch {
            }
        }

        const savedScroll = sessionStorage.getItem(STORAGE_SCROLL_KEY);
        if (savedScroll !== null) {
            sessionStorage.removeItem(STORAGE_SCROLL_KEY);
            window.scrollTo({ top: parseInt(savedScroll, 10) || 0, behavior: 'instant' });
        }

        document.querySelectorAll('.courses-retos-list form').forEach(form => {
            form.addEventListener('submit', () => {
                const collapse = form.closest('.collapse');
                guardarAcordeonesAbiertos(collapse && collapse.id ? `#${collapse.id}` : null);
            });
        });

        const formNuevoReto = document.querySelector('#modal-nuevo-reto form');
        formNuevoReto?.addEventListener('submit', () => {
            const cursoId = document.getElementById('reto-curso')?.value;
            guardarAcordeonesAbiertos(cursoId ? `#curso-retos-${cursoId}` : null);
        });

        const formEditarReto = document.querySelector('#modal-editar-reto form');
        formEditarReto?.addEventListener('submit', () => {
            const cursoId = document.getElementById('edit-reto-curso')?.value;
            guardarAcordeonesAbiertos(cursoId ? `#curso-retos-${cursoId}` : null);
        });

        document.querySelectorAll('[data-action="abrir-modal-nuevo-reto-curso"]').forEach(btn => {
            btn.addEventListener('click', (e) => {
                e.stopPropagation();
                const cursoId = btn.getAttribute('data-curso-id');
                const modal = document.getElementById('modal-nuevo-reto');
                const cursoSelect = document.getElementById('reto-curso');

                if (cursoSelect && cursoId) {
                    cursoSelect.value = cursoId;
                    cursoSelect.dispatchEvent(new Event('change'));
                }

                if (modal) {
                    modal.classList.remove('d-none');
                    const nombreInput = document.getElementById('reto-nombre');
                    if (nombreInput) {
                        nombreInput.value = '';
                        setTimeout(() => nombreInput.focus(), 50);
                    }
                }
            });
        });

        const modalEliminarReto = document.getElementById('modal-eliminar-reto');
        const formEliminarReto = document.getElementById('form-eliminar-reto');
        const pasoReto1 = document.getElementById('eliminar-reto-paso-1');
        const pasoReto2 = document.getElementById('eliminar-reto-paso-2');
        const btnRetoSiguiente = document.getElementById('btn-eliminar-reto-siguiente');
        const btnRetoVolver = document.getElementById('btn-eliminar-reto-volver');
        const checkConfirmarReto = document.getElementById('confirmar-eliminacion-reto-check');
        const btnRetoConfirmar = document.getElementById('btn-eliminar-reto-confirmar');

        function resetearModalEliminarReto() {
            pasoReto1?.classList.remove('d-none');
            pasoReto2?.classList.add('d-none');
            if (checkConfirmarReto) checkConfirmarReto.checked = false;
            if (btnRetoConfirmar) btnRetoConfirmar.disabled = true;
        }

        document.querySelectorAll('[data-modal-open="modal-eliminar-reto"]').forEach(btn => {
            btn.addEventListener('click', () => {
                const id = btn.getAttribute('data-reto-id') || '';
                const nombre = btn.getAttribute('data-reto-nombre') || '';
                const curso = btn.getAttribute('data-reto-curso') || '';
                const etiqueta = nombre + (curso ? ` (${curso})` : '');

                const idInput = document.getElementById('eliminar-reto-id');
                if (idInput) idInput.value = id;

                const nombreTxt = document.getElementById('eliminar-reto-nombre');
                if (nombreTxt) nombreTxt.textContent = etiqueta;

                const nombreConfirmTxt = document.getElementById('eliminar-reto-nombre-confirm');
                if (nombreConfirmTxt) nombreConfirmTxt.textContent = etiqueta;

                resetearModalEliminarReto();
            });
        });

        btnRetoSiguiente?.addEventListener('click', () => {
            pasoReto1?.classList.add('d-none');
            pasoReto2?.classList.remove('d-none');
            if (checkConfirmarReto) checkConfirmarReto.checked = false;
            if (btnRetoConfirmar) btnRetoConfirmar.disabled = true;
        });

        btnRetoVolver?.addEventListener('click', resetearModalEliminarReto);

        if (checkConfirmarReto && btnRetoConfirmar) {
            checkConfirmarReto.addEventListener('change', () => {
                btnRetoConfirmar.disabled = !checkConfirmarReto.checked;
            });
        }

        formEliminarReto?.addEventListener('submit', (e) => {
            const enPaso2 = pasoReto2 && !pasoReto2.classList.contains('d-none');
            const confirmado = checkConfirmarReto && checkConfirmarReto.checked;
            if (!enPaso2 || !confirmado) {
                e.preventDefault();
                return;
            }
            guardarAcordeonesAbiertos(null);
        });

        if (modalEliminarReto) {
            modalEliminarReto.querySelectorAll('[data-modal-close]').forEach(btn => {
                btn.addEventListener('click', resetearModalEliminarReto);
            });
            modalEliminarReto.addEventListener('click', (e) => {
                if (e.target === modalEliminarReto) {
                    resetearModalEliminarReto();
                }
            });
        }

        const modalEstadoReto = document.getElementById('modal-estado-reto');
        const formEstadoReto = document.getElementById('form-estado-reto');
        const pasoEstado1 = document.getElementById('estado-reto-paso-1');
        const pasoEstado2 = document.getElementById('estado-reto-paso-2');
        const btnEstadoSiguiente = document.getElementById('btn-estado-reto-siguiente');
        const btnEstadoVolver = document.getElementById('btn-estado-reto-volver');
        const checkConfirmarEstado = document.getElementById('confirmar-estado-reto-check');
        const btnEstadoConfirmar = document.getElementById('btn-estado-reto-confirmar');
        let estadoRetoCursoTarget = null;

        function resetearModalEstadoReto() {
            pasoEstado1?.classList.remove('d-none');
            pasoEstado2?.classList.add('d-none');
            if (checkConfirmarEstado) checkConfirmarEstado.checked = false;
            if (btnEstadoConfirmar) btnEstadoConfirmar.disabled = true;
        }

        document.querySelectorAll('[data-modal-open="modal-estado-reto"]').forEach(btn => {
            btn.addEventListener('click', () => {
                const accion = btn.getAttribute('data-accion') || 'FINALIZAR';
                const actionUrl = btn.getAttribute('data-action-url') || '';
                const nombre = btn.getAttribute('data-reto-nombre') || '';
                const curso = btn.getAttribute('data-reto-curso') || '';
                const cursoId = btn.getAttribute('data-curso-id') || '';
                const etiqueta = nombre + (curso ? ` (${curso})` : '');

                estadoRetoCursoTarget = cursoId ? `#curso-retos-${cursoId}` : null;
                formEstadoReto?.setAttribute('action', actionUrl);

                const tituloEl = document.getElementById('estado-reto-titulo-texto');
                const iconEl = document.getElementById('estado-reto-icon');
                const preguntaEl = document.getElementById('estado-reto-pregunta');
                const detalleEl = document.getElementById('estado-reto-detalle');
                const nombreEl = document.getElementById('estado-reto-nombre');
                const nombreConfirmEl = document.getElementById('estado-reto-nombre-confirm');
                const alertaBox = document.getElementById('estado-reto-alerta-box');
                const alertaIntro = document.getElementById('estado-reto-alerta-intro');
                const alertaPie = document.getElementById('estado-reto-alerta-pie');
                const checkLabel = document.getElementById('confirmar-estado-reto-label');

                if (nombreEl) nombreEl.textContent = etiqueta;
                if (nombreConfirmEl) nombreConfirmEl.textContent = etiqueta;

                if (accion === 'INICIAR') {
                    if (tituloEl) tituloEl.textContent = 'Iniciar Reto';
                    if (iconEl) {
                        iconEl.className = 'bi bi-play-circle';
                        iconEl.style.color = 'var(--color-success)';
                    }
                    if (preguntaEl) preguntaEl.textContent = '¿Estás seguro de que deseas iniciar el reto:';
                    if (detalleEl) {
                        detalleEl.textContent = '';
                        detalleEl.classList.add('d-none');
                    }
                    if (alertaBox) alertaBox.className = 'phase-warning-box mb-3';
                    if (alertaIntro) alertaIntro.textContent = 'Vas a iniciar y poner en curso el reto:';
                    if (alertaPie) alertaPie.textContent = 'Los equipos asignados a este reto podrán trabajar en su tablero.';
                    if (checkLabel) checkLabel.textContent = 'Confirmo que deseo iniciar este reto.';
                    if (btnEstadoSiguiente) btnEstadoSiguiente.className = 'btn--primary';
                    if (btnEstadoConfirmar) {
                        btnEstadoConfirmar.className = 'btn--primary text-nowrap';
                        btnEstadoConfirmar.textContent = 'Iniciar definitivamente';
                    }
                } else {
                    if (tituloEl) tituloEl.textContent = 'Finalizar Reto';
                    if (iconEl) {
                        iconEl.className = 'bi bi-flag';
                        iconEl.style.color = 'var(--color-error)';
                    }
                    if (preguntaEl) preguntaEl.textContent = '¿Estás seguro de que deseas finalizar el reto:';
                    if (detalleEl) {
                        detalleEl.textContent = 'Al finalizarlo, el reto pasará a estado Finalizado y sus grupos quedarán cerrados en modo historial de solo lectura.';
                        detalleEl.classList.remove('d-none');
                    }
                    if (alertaBox) alertaBox.className = 'confirm-danger-box mb-3';
                    if (alertaIntro) alertaIntro.textContent = 'Vas a finalizar definitivamente el reto:';
                    if (alertaPie) alertaPie.textContent = 'Esta operación no se puede deshacer.';
                    if (checkLabel) checkLabel.textContent = 'Confirmo que deseo finalizar permanentemente este reto.';
                    if (btnEstadoSiguiente) btnEstadoSiguiente.className = 'btn--danger btn--sm px-3 py-2';
                    if (btnEstadoConfirmar) {
                        btnEstadoConfirmar.className = 'btn--danger btn--sm px-3 py-2 text-nowrap';
                        btnEstadoConfirmar.textContent = 'Finalizar definitivamente';
                    }
                }

                resetearModalEstadoReto();
            });
        });

        btnEstadoSiguiente?.addEventListener('click', () => {
            pasoEstado1?.classList.add('d-none');
            pasoEstado2?.classList.remove('d-none');
            if (checkConfirmarEstado) checkConfirmarEstado.checked = false;
            if (btnEstadoConfirmar) btnEstadoConfirmar.disabled = true;
        });

        btnEstadoVolver?.addEventListener('click', resetearModalEstadoReto);

        if (checkConfirmarEstado && btnEstadoConfirmar) {
            checkConfirmarEstado.addEventListener('change', () => {
                btnEstadoConfirmar.disabled = !checkConfirmarEstado.checked;
            });
        }

        formEstadoReto?.addEventListener('submit', (e) => {
            const enPaso2 = pasoEstado2 && !pasoEstado2.classList.contains('d-none');
            const confirmado = checkConfirmarEstado && checkConfirmarEstado.checked;
            if (!enPaso2 || !confirmado) {
                e.preventDefault();
                return;
            }
            guardarAcordeonesAbiertos(estadoRetoCursoTarget);
        });

        if (modalEstadoReto) {
            modalEstadoReto.querySelectorAll('[data-modal-close]').forEach(btn => {
                btn.addEventListener('click', resetearModalEstadoReto);
            });
            modalEstadoReto.addEventListener('click', (e) => {
                if (e.target === modalEstadoReto) {
                    resetearModalEstadoReto();
                }
            });
        }

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') {
                resetearModalEliminarReto();
                resetearModalEstadoReto();
            }
        });
    }

    function initAdminPromocion() {
        const formPromocion = document.getElementById('form-promocion');
        const modalElement = document.getElementById('modal-confirmar-cierre');
        if (!formPromocion && !modalElement) return;

        const btnPreparar = document.getElementById('btn-preparar-cierre');
        const btnConfirmar = document.getElementById('btn-confirmar-submit');
        const buscador = document.getElementById('buscador-alumnos');

        const cursoSugeridoNombre = formPromocion ? (formPromocion.dataset.cursoSugeridoNombre || '') : '';
        const etiquetaCursoNuevo = formPromocion ? (formPromocion.dataset.etiquetaCursoNuevo || '') : '';

        function actualizarInfoDestino(fila) {
            const selectAccion = fila.querySelector('.select-accion');
            const box = fila.querySelector('.destino-info');
            const texto = fila.querySelector('.destino-info-texto');
            const icono = box ? box.querySelector('i') : null;
            if (!selectAccion || !box || !texto) return;

            const valor = selectAccion.value;
            box.classList.remove('destino-info-box--highlight');

            switch (valor) {
                case 'PROMOCIONAR':
                    box.classList.add('destino-info-box--highlight');
                    if (cursoSugeridoNombre) {
                        texto.textContent = `Asignar a: ${cursoSugeridoNombre}`;
                        if (icono) icono.className = 'bi bi-arrow-up-circle text-primary flex-shrink-0';
                    } else if (etiquetaCursoNuevo) {
                        texto.textContent = `Crear y asignar: ${etiquetaCursoNuevo}`;
                        if (icono) icono.className = 'bi bi-plus-circle text-success flex-shrink-0';
                    } else {
                        texto.textContent = 'Promoción a curso superior';
                        if (icono) icono.className = 'bi bi-arrow-up-circle text-primary flex-shrink-0';
                    }
                    break;
                case 'FIN_CICLO':
                    texto.textContent = 'No aplica (Fin de ciclo formativo)';
                    if (icono) icono.className = 'bi bi-mortarboard flex-shrink-0';
                    break;
                case 'REPETIR':
                    texto.textContent = 'Se desasigna del curso actual';
                    if (icono) icono.className = 'bi bi-arrow-repeat text-warning flex-shrink-0';
                    break;
                case 'CAMBIO_CICLO':
                    texto.textContent = 'Se desasigna del curso actual';
                    if (icono) icono.className = 'bi bi-shuffle text-info flex-shrink-0';
                    break;
                case 'BAJA_ACADEMICA':
                    texto.textContent = 'Se desasigna del curso y pasa a inactivo';
                    if (icono) icono.className = 'bi bi-person-x text-danger flex-shrink-0';
                    break;
                default:
                    texto.textContent = '';
            }
        }

        document.querySelectorAll('.fila-alumno').forEach(fila => {
            actualizarInfoDestino(fila);
            const selectAccion = fila.querySelector('.select-accion');
            selectAccion?.addEventListener('change', () => actualizarInfoDestino(fila));
        });

        buscador?.addEventListener('input', () => {
            const filtro = buscador.value.trim().toLowerCase();
            document.querySelectorAll('.fila-alumno').forEach(fila => {
                const nombre = (fila.getAttribute('data-nombre') || '').toLowerCase();
                const correo = (fila.getAttribute('data-correo') || '').toLowerCase();
                fila.style.display = (nombre.includes(filtro) || correo.includes(filtro)) ? '' : 'none';
            });
        });

        const pasoCierre1 = document.getElementById('cierre-paso-1');
        const pasoCierre2 = document.getElementById('cierre-paso-2');
        const btnCierreSiguiente = document.getElementById('btn-cierre-siguiente');
        const btnCierreVolver = document.getElementById('btn-cierre-volver');
        const checkConfirmarCierre = document.getElementById('confirmar-cierre-check');

        function resetearModalCierre() {
            pasoCierre1?.classList.remove('d-none');
            pasoCierre2?.classList.add('d-none');
            if (checkConfirmarCierre) checkConfirmarCierre.checked = false;
            if (btnConfirmar) btnConfirmar.disabled = true;
        }

        if (btnPreparar && modalElement) {
            btnPreparar.addEventListener('click', () => {
                let promocionados = 0;
                let finCiclo = 0;
                let repetidores = 0;
                let cambios = 0;
                let bajas = 0;

                document.querySelectorAll('.fila-alumno').forEach(fila => {
                    const selectAccion = fila.querySelector('.select-accion');
                    if (!selectAccion) return;
                    switch (selectAccion.value) {
                        case 'PROMOCIONAR': promocionados++; break;
                        case 'FIN_CICLO': finCiclo++; break;
                        case 'REPETIR': repetidores++; break;
                        case 'CAMBIO_CICLO': cambios++; break;
                        case 'BAJA_ACADEMICA': bajas++; break;
                    }
                });

                const rowCursoNuevo = document.getElementById('resumen-curso-nuevo-row');
                const textoCursoNuevo = document.getElementById('resumen-curso-nuevo');
                if (rowCursoNuevo && textoCursoNuevo) {
                    if (promocionados > 0 && etiquetaCursoNuevo) {
                        textoCursoNuevo.textContent = etiquetaCursoNuevo;
                        rowCursoNuevo.classList.remove('d-none');
                        rowCursoNuevo.classList.add('d-flex');
                    } else {
                        rowCursoNuevo.classList.remove('d-flex');
                        rowCursoNuevo.classList.add('d-none');
                    }
                }

                const elPromocionados = document.getElementById('resumen-promocionados');
                if (elPromocionados) elPromocionados.textContent = promocionados;
                const elFinCiclo = document.getElementById('resumen-fin-ciclo');
                if (elFinCiclo) elFinCiclo.textContent = finCiclo;
                const elRepetidores = document.getElementById('resumen-repetidores');
                if (elRepetidores) elRepetidores.textContent = repetidores;
                const elCambios = document.getElementById('resumen-cambios');
                if (elCambios) elCambios.textContent = cambios;
                const elBajas = document.getElementById('resumen-bajas');
                if (elBajas) elBajas.textContent = bajas;

                resetearModalCierre();
                modalElement.classList.remove('d-none');
            });
        }

        btnCierreSiguiente?.addEventListener('click', () => {
            pasoCierre1?.classList.add('d-none');
            pasoCierre2?.classList.remove('d-none');
            if (checkConfirmarCierre) checkConfirmarCierre.checked = false;
            if (btnConfirmar) btnConfirmar.disabled = true;
        });

        btnCierreVolver?.addEventListener('click', resetearModalCierre);

        if (checkConfirmarCierre && btnConfirmar) {
            checkConfirmarCierre.addEventListener('change', () => {
                btnConfirmar.disabled = !checkConfirmarCierre.checked;
            });
        }

        if (btnConfirmar && formPromocion) {
            btnConfirmar.addEventListener('click', () => {
                if (!checkConfirmarCierre || !checkConfirmarCierre.checked) return;
                formPromocion.submit();
            });
        }

        if (modalElement) {
            modalElement.querySelectorAll('[data-modal-close]').forEach(btn => {
                btn.addEventListener('click', resetearModalCierre);
            });
            modalElement.addEventListener('click', (e) => {
                if (e.target === modalElement) resetearModalCierre();
            });
        }

        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape') resetearModalCierre();
        });
    }

    initAdminCursos();
    initAdminUsuarios();
    initAdminRetos();
    initAdminPromocion();
});
