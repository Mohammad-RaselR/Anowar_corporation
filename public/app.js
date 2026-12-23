(function () {
  "use strict";

  const THEME_KEY = "anwar_corp_theme";
  const PAGE_LABELS = {
    overview: "Overview",
    systems: "Practice & Systems",
    registry: "Statutory Registry",
    office: "Dhaka Headquarters",
    contact: "Correspondence Desk",
    dossier: "Full Dossier"
  };

  const QUICK_FIND_ITEMS = [
    { label: "Overview — Entity Profile & Charter", meta: "Page", action: "nav", target: "overview" },
    { label: "Practice & Systems — Operational Divisions", meta: "Page", action: "nav", target: "systems" },
    { label: "Statutory Registry — RJSC Table & Certificate", meta: "Database", action: "nav", target: "registry" },
    { label: "Dhaka Headquarters — Ka 61/6 Nodda, 1212", meta: "Location", action: "nav", target: "office" },
    { label: "Correspondence Desk — Submit Inquiry", meta: "Form", action: "nav", target: "contact" },
    { label: "Full Dossier — Printable Unified Record", meta: "Document", action: "nav", target: "dossier" },
    { label: "Copy Registration ID: 731902581", meta: "Copy", action: "copy", target: "731902581" },
    { label: "Copy Incorporation No.: C-174802/2019", meta: "Copy", action: "copy", target: "C-174802/2019" },
    { label: "Copy Issue Details: Issue No. 169856 Date:20/08/2019", meta: "Copy", action: "copy", target: "Issue No. 169856 Date:20/08/2019" },
    { label: "Copy Office Address: Ka 61/6 Nodda Dhaka, 1212 Bangladesh", meta: "Copy", action: "copy", target: "Ka 61/6 Nodda Dhaka, 1212 Bangladesh" }
  ];

  let activeView = "overview";

  function initTheme() {
    const root = document.documentElement;
    try {
      const saved = localStorage.getItem(THEME_KEY);
      if (saved === "light" || saved === "dark") {
        root.setAttribute("data-theme", saved);
      }
    } catch (_) {
      /* Ignore storage access issues */
    }

    function toggleTheme() {
      const current = root.getAttribute("data-theme") === "dark" ? "dark" : "light";
      const next = current === "dark" ? "light" : "dark";
      root.setAttribute("data-theme", next);
      try {
        localStorage.setItem(THEME_KEY, next);
      } catch (_) {
        /* Ignore storage access issues */
      }
    }

    ["theme-toggle", "theme-toggle-sidebar"].forEach(function (id) {
      const btn = document.getElementById(id);
      if (btn) {
        btn.addEventListener("click", toggleTheme);
      }
    });
  }

  function copyText(text) {
    if (navigator.clipboard && typeof navigator.clipboard.writeText === "function") {
      return navigator.clipboard.writeText(text).then(
        function () {
          return true;
        },
        function () {
          return fallbackCopy(text);
        }
      );
    }
    return Promise.resolve(fallbackCopy(text));
  }

  function fallbackCopy(text) {
    try {
      const area = document.createElement("textarea");
      area.value = text;
      area.setAttribute("readonly", "");
      area.className = "sr-only";
      document.body.appendChild(area);
      area.select();
      const ok = document.execCommand("copy");
      document.body.removeChild(area);
      return ok;
    } catch (_) {
      return false;
    }
  }

  function flashButton(btn, label) {
    const prev = btn.textContent;
    btn.classList.add("is-copied");
    if (label) {
      btn.textContent = label;
    }
    window.setTimeout(function () {
      btn.classList.remove("is-copied");
      if (label) {
        btn.textContent = prev;
      }
    }, 1400);
  }

  function initCopyControls() {
    document.querySelectorAll("[data-copy]").forEach(function (btn) {
      btn.addEventListener("click", function () {
        const value = btn.getAttribute("data-copy");
        if (!value) {
          return;
        }
        copyText(value).then(function (ok) {
          if (ok) {
            const isPin = btn.classList.contains("pin-item");
            flashButton(btn, isPin ? null : "Copied");
          }
        });
      });
    });

    const copyUrlBtn = document.getElementById("copy-page-link");
    if (copyUrlBtn) {
      copyUrlBtn.addEventListener("click", function () {
        copyText(window.location.href).then(function (ok) {
          if (ok) {
            flashButton(copyUrlBtn, "Copied");
          }
        });
      });
    }
  }

  function renderFullDossier() {
    const mount = document.getElementById("dossier-mount");
    if (!mount || mount.childElementCount > 0) {
      return;
    }

    const sections = [
      { title: "01 · Practice & Systems", sourceId: "capabilities-container" },
      { title: "02 · Statutory Registry Table", sourceId: "reg-panel-table" },
      { title: "03 · Certificate of Incorporation Extract", sourceId: "reg-panel-cert" },
      { title: "04 · Dhaka Headquarters", sourceId: "view-office" }
    ];

    sections.forEach(function (item) {
      const src = document.getElementById(item.sourceId);
      if (!src) {
        return;
      }
      const wrapper = document.createElement("div");
      wrapper.className = "dossier-block";
      const heading = document.createElement("h3");
      heading.textContent = item.title;
      wrapper.appendChild(heading);

      const clone = src.cloneNode(true);
      clone.removeAttribute("id");
      clone.removeAttribute("hidden");
      clone.querySelectorAll("[id]").forEach(function (el) {
        el.removeAttribute("id");
      });
      clone.querySelectorAll(".pane-header").forEach(function (header) {
        header.remove();
      });
      wrapper.appendChild(clone);
      mount.appendChild(wrapper);
    });
  }

  function activateView(viewKey, updateHash) {
    if (!Object.prototype.hasOwnProperty.call(PAGE_LABELS, viewKey)) {
      viewKey = "overview";
    }
    activeView = viewKey;

    if (viewKey === "dossier") {
      renderFullDossier();
    }

    document.querySelectorAll("[data-view]").forEach(function (section) {
      const match = section.getAttribute("data-view") === viewKey;
      section.hidden = !match;
      section.classList.toggle("is-active", match);
    });

    document.querySelectorAll("[data-nav]").forEach(function (btn) {
      if (btn.classList.contains("sidebar-link") || btn.classList.contains("canvas-tab")) {
        const isMatch = btn.getAttribute("data-nav") === viewKey;
        btn.classList.toggle("is-active", isMatch);
        if (btn.classList.contains("sidebar-link")) {
          if (isMatch) {
            btn.setAttribute("aria-current", "page");
          } else {
            btn.removeAttribute("aria-current");
          }
        }
        if (btn.classList.contains("canvas-tab")) {
          btn.setAttribute("aria-selected", String(isMatch));
        }
      }
    });

    const crumb = document.getElementById("active-page-crumb");
    if (crumb) {
      crumb.textContent = PAGE_LABELS[viewKey];
    }

    if (updateHash) {
      const targetHash = "#/" + viewKey;
      if (window.location.hash !== targetHash) {
        history.replaceState(null, "", targetHash);
      }
    }

    closeMobileSidebar();
    window.scrollTo({ top: 0, behavior: "auto" });
  }

  function initNavigation() {
    document.querySelectorAll("[data-nav]").forEach(function (el) {
      el.addEventListener("click", function () {
        const target = el.getAttribute("data-nav");
        activateView(target, true);
      });
    });

    function syncFromHash() {
      const raw = (window.location.hash || "").replace(/^#\/?/, "").toLowerCase();
      if (raw && Object.prototype.hasOwnProperty.call(PAGE_LABELS, raw)) {
        activateView(raw, false);
      }
    }

    window.addEventListener("hashchange", syncFromHash);
    syncFromHash();
  }

  function closeMobileSidebar() {
    const shell = document.getElementById("workspace-shell");
    const backdrop = document.getElementById("sidebar-backdrop");
    if (shell) {
      shell.classList.remove("is-mobile-open");
    }
    if (backdrop) {
      backdrop.hidden = true;
    }
  }

  function initSidebarToggle() {
    const shell = document.getElementById("workspace-shell");
    const toggle = document.getElementById("sidebar-toggle");
    const backdrop = document.getElementById("sidebar-backdrop");
    if (!shell || !toggle) {
      return;
    }

    toggle.addEventListener("click", function () {
      const isMobile = window.matchMedia("(max-width: 960px)").matches;
      if (isMobile) {
        const nextOpen = !shell.classList.contains("is-mobile-open");
        shell.classList.toggle("is-mobile-open", nextOpen);
        if (backdrop) {
          backdrop.hidden = !nextOpen;
        }
        toggle.setAttribute("aria-expanded", String(nextOpen));
      } else {
        const collapsed = !shell.classList.contains("is-sidebar-collapsed");
        shell.classList.toggle("is-sidebar-collapsed", collapsed);
        toggle.setAttribute("aria-expanded", String(!collapsed));
      }
    });

    if (backdrop) {
      backdrop.addEventListener("click", closeMobileSidebar);
    }
  }

  function initCapabilitiesToggle() {
    const boardBtn = document.getElementById("cap-mode-board");
    const listBtn = document.getElementById("cap-mode-list");
    const container = document.getElementById("capabilities-container");
    if (!boardBtn || !listBtn || !container) {
      return;
    }

    boardBtn.addEventListener("click", function () {
      container.setAttribute("data-mode", "board");
      boardBtn.classList.add("is-active");
      listBtn.classList.remove("is-active");
    });

    listBtn.addEventListener("click", function () {
      container.setAttribute("data-mode", "list");
      listBtn.classList.add("is-active");
      boardBtn.classList.remove("is-active");
    });
  }

  function initRegistryViews() {
    const tabs = {
      table: { btn: document.getElementById("reg-tab-table"), panel: document.getElementById("reg-panel-table") },
      gallery: { btn: document.getElementById("reg-tab-gallery"), panel: document.getElementById("reg-panel-gallery") },
      cert: { btn: document.getElementById("reg-tab-cert"), panel: document.getElementById("reg-panel-cert") }
    };
    const filterInput = document.getElementById("registry-filter");
    const tbody = document.getElementById("registry-tbody");
    const emptyMsg = document.getElementById("registry-empty");

    Object.keys(tabs).forEach(function (mode) {
      const entry = tabs[mode];
      if (!entry.btn || !entry.panel) {
        return;
      }
      entry.btn.addEventListener("click", function () {
        Object.keys(tabs).forEach(function (k) {
          const isCurrent = k === mode;
          tabs[k].btn.classList.toggle("is-active", isCurrent);
          tabs[k].btn.setAttribute("aria-selected", String(isCurrent));
          tabs[k].panel.hidden = !isCurrent;
        });
        if (filterInput) {
          filterInput.disabled = mode !== "table";
        }
      });
    });

    if (filterInput && tbody) {
      const rows = Array.prototype.slice.call(tbody.querySelectorAll("tr"));
      filterInput.addEventListener("input", function () {
        const q = filterInput.value.trim().toLowerCase();
        let visible = 0;
        rows.forEach(function (row) {
          const text = (row.getAttribute("data-filter") || row.textContent || "").toLowerCase();
          const show = !q || text.indexOf(q) !== -1;
          row.hidden = !show;
          if (show) {
            visible += 1;
          }
        });
        if (emptyMsg) {
          emptyMsg.hidden = visible > 0;
        }
      });
    }
  }

  function initQuickFind() {
    const overlay = document.getElementById("quick-find-modal");
    const openBtn = document.getElementById("open-quick-find");
    const closeBtn = document.getElementById("qf-close");
    const input = document.getElementById("qf-input");
    const resultsList = document.getElementById("qf-results");
    if (!overlay || !input || !resultsList) {
      return;
    }

    function executeItem(item) {
      closeModal();
      if (item.action === "nav") {
        activateView(item.target, true);
      } else if (item.action === "copy") {
        copyText(item.target);
      }
    }

    function renderResults(query) {
      resultsList.textContent = "";
      const q = (query || "").trim().toLowerCase();
      const filtered = QUICK_FIND_ITEMS.filter(function (item) {
        return !q || item.label.toLowerCase().indexOf(q) !== -1 || item.meta.toLowerCase().indexOf(q) !== -1;
      });

      filtered.forEach(function (item, idx) {
        const li = document.createElement("li");
        const btn = document.createElement("button");
        btn.type = "button";
        btn.className = "qf-item-btn" + (idx === 0 ? " is-selected" : "");
        const titleSpan = document.createElement("span");
        titleSpan.textContent = item.label;
        const metaSpan = document.createElement("span");
        metaSpan.className = "qf-item-meta";
        metaSpan.textContent = item.meta;
        btn.appendChild(titleSpan);
        btn.appendChild(metaSpan);
        btn.addEventListener("click", function () {
          executeItem(item);
        });
        li.appendChild(btn);
        resultsList.appendChild(li);
      });
    }

    function openModal() {
      overlay.hidden = false;
      input.value = "";
      renderResults("");
      input.focus();
    }

    function closeModal() {
      overlay.hidden = true;
    }

    if (openBtn) {
      openBtn.addEventListener("click", openModal);
    }
    if (closeBtn) {
      closeBtn.addEventListener("click", closeModal);
    }
    overlay.addEventListener("click", function (event) {
      if (event.target === overlay) {
        closeModal();
      }
    });
    input.addEventListener("input", function () {
      renderResults(input.value);
    });
    input.addEventListener("keydown", function (event) {
      if (event.key === "Enter") {
        const first = resultsList.querySelector(".qf-item-btn");
        if (first) {
          event.preventDefault();
          first.click();
        }
      }
    });

    document.addEventListener("keydown", function (event) {
      if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === "k") {
        event.preventDefault();
        if (overlay.hidden) {
          openModal();
        } else {
          closeModal();
        }
      } else if (event.key === "Escape" && !overlay.hidden) {
        closeModal();
      }
    });
  }

  function initPrintButtons() {
    ["print-dossier-btn", "dossier-print-btn"].forEach(function (id) {
      const btn = document.getElementById(id);
      if (!btn) {
        return;
      }
      btn.addEventListener("click", function () {
        if (activeView !== "dossier") {
          activateView("dossier", true);
        }
        window.setTimeout(function () {
          window.print();
        }, 60);
      });
    });
  }

  function initInquiryForm() {
    const form = document.getElementById("inquiry-form");
    const submitBtn = document.getElementById("submit-btn");
    const statusBox = document.getElementById("form-status");
    if (!form || !submitBtn || !statusBox) {
      return;
    }

    const fieldNames = ["name", "organization", "email", "subject", "message"];

    function clearFeedback() {
      fieldNames.forEach(function (k) {
        const err = document.getElementById("err-" + k);
        if (err) {
          err.textContent = "";
        }
      });
      statusBox.hidden = true;
      statusBox.textContent = "";
    }

    function setStatus(title, detail) {
      statusBox.textContent = "";
      const strong = document.createElement("strong");
      strong.textContent = title;
      const span = document.createElement("span");
      span.textContent = detail;
      statusBox.appendChild(strong);
      statusBox.appendChild(span);
      statusBox.hidden = false;
    }

    form.addEventListener("submit", function (event) {
      event.preventDefault();
      clearFeedback();

      const payload = {
        name: form.elements.name.value.trim(),
        organization: form.elements.organization.value.trim(),
        email: form.elements.email.value.trim(),
        subject: form.elements.subject.value.trim(),
        message: form.elements.message.value.trim()
      };

      submitBtn.disabled = true;
      const prev = submitBtn.textContent;
      submitBtn.textContent = "Recording...";

      fetch("/api/inquiries", {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Accept": "application/json"
        },
        body: JSON.stringify(payload)
      })
        .then(function (response) {
          return response.json().then(function (data) {
            return { ok: response.ok, data: data };
          });
        })
        .then(function (result) {
          if (!result.ok) {
            if (result.data.fields) {
              Object.keys(result.data.fields).forEach(function (k) {
                const el = document.getElementById("err-" + k);
                if (el) {
                  el.textContent = result.data.fields[k];
                }
              });
            }
            setStatus("Submission incomplete", result.data.error || "Please verify your inputs.");
            return;
          }
          form.reset();
          setStatus(
            "Inquiry logged · Reference " + result.data.referenceId,
            "Recorded by ANWAR CORPORATION backend at " + result.data.receivedAt + "."
          );
        })
        .catch(function () {
          setStatus(
            "Connection unavailable",
            "Could not reach the Java backend endpoint. Verify the server is running."
          );
        })
        .finally(function () {
          submitBtn.disabled = false;
          submitBtn.textContent = prev;
        });
    });
  }

  initTheme();
  initCopyControls();
  initNavigation();
  initSidebarToggle();
  initCapabilitiesToggle();
  initRegistryViews();
  initQuickFind();
  initPrintButtons();
  initInquiryForm();
})();
