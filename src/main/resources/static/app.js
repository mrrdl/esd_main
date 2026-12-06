/* Hostel Room Swap - front-end (vanilla JS, no build step).
 * All dynamic text is inserted with textContent / text nodes, never innerHTML (prevents XSS). */
(function () {
  'use strict';

  var appEl = document.getElementById('app');
  var toastsEl = document.getElementById('toasts');
  var state = { me: null, tab: null, loginError: null };

  // ------------------------------------------------------------------ helpers
  function el(tag, props) {
    var node = document.createElement(tag);
    var children = Array.prototype.slice.call(arguments, 2);
    Object.keys(props || {}).forEach(function (k) {
      var v = props[k];
      if (v === null || v === undefined || v === false) return;
      if (k === 'class') node.className = v;
      else if (k === 'text') node.textContent = v;
      else if (k.indexOf('on') === 0 && typeof v === 'function') node.addEventListener(k.slice(2), v);
      else if (k === 'value' || k === 'checked' || k === 'disabled' || k === 'selected') node[k] = v;
      else node.setAttribute(k, v === true ? '' : String(v));
    });
    (function add(list) {
      list.forEach(function (c) {
        if (c === null || c === undefined || c === false) return;
        if (Array.isArray(c)) add(c);
        else node.appendChild(typeof c === 'object' ? c : document.createTextNode(String(c)));
      });
    })(children);
    return node;
  }

  function clear(node) { while (node.firstChild) node.removeChild(node.firstChild); }

  function toast(message, kind) {
    var t = el('div', { class: 'toast ' + (kind || ''), role: 'status', text: message });
    toastsEl.appendChild(t);
    setTimeout(function () { if (t.parentNode) t.parentNode.removeChild(t); }, 5000);
  }

  function fmtDate(s) {
    if (!s) return '';
    var d = new Date(s);
    return isNaN(d.getTime()) ? s : d.toLocaleString();
  }

  function ApiError(status, message, fieldErrors) {
    this.status = status;
    this.message = message;
    this.fieldErrors = fieldErrors || null;
  }

  function csrfToken() {
    var m = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/);
    return m ? decodeURIComponent(m[1]) : '';
  }

  function api(method, url, body) {
    var opts = { method: method, credentials: 'same-origin', headers: { 'Accept': 'application/json' } };
    if (method !== 'GET') {
      opts.headers['X-XSRF-TOKEN'] = csrfToken();
      if (body !== undefined) {
        opts.headers['Content-Type'] = 'application/json';
        opts.body = JSON.stringify(body);
      }
    }
    return fetch(url, opts).then(function (res) {
      if (res.status === 401) {
        throw new ApiError(401, 'Your session has expired. Please sign in again.');
      }
      if (res.status === 204) return null;
      return res.text().then(function (text) {
        var data = null;
        if (text) { try { data = JSON.parse(text); } catch (e) { data = null; } }
        if (!res.ok) {
          var msg = (data && data.message) ||
            (res.status === 403 ? 'This action is not allowed, or your session has expired. Refresh the page and try again.'
                                : 'Request failed (' + res.status + ').');
          throw new ApiError(res.status, msg, data && data.fieldErrors);
        }
        return data;
      });
    }, function () {
      throw new ApiError(0, 'Cannot reach the server. Check your connection and try again.');
    });
  }

  /** Common error handling for user actions. */
  function fail(err, formErrorBox) {
    if (err && err.status === 401) {
      state.me = null;
      state.loginError = err.message;
      render();
      return;
    }
    var msg = err && err.message ? err.message : 'Something went wrong.';
    if (formErrorBox) {
      clear(formErrorBox);
      var parts = [msg];
      if (err.fieldErrors) {
        parts = Object.keys(err.fieldErrors).map(function (k) { return err.fieldErrors[k]; });
      }
      parts.forEach(function (p) { formErrorBox.appendChild(el('div', { text: p })); });
      formErrorBox.hidden = false;
    } else {
      toast(msg, 'error');
    }
  }

  function setBusy(btn, busy) { if (btn) btn.disabled = busy; }

  // ------------------------------------------------------------------ views: login
  function renderLogin() {
    clear(appEl);
    var card = el('div', { class: 'login-card' },
      el('div', { class: 'plates', 'aria-hidden': 'true' },
        plate('Block A', 'A-101'), el('span', { class: 'swap-glyph', text: '\u21C4' }), plate('Block B', 'B-204')),
      el('h1', { text: 'Hostel room swap' }),
      el('p', { text: 'Ask another student to exchange rooms with you, or manage hostel rooms as an admin. Sign in with the Google account registered with the hostel office.' }),
      state.loginError ? el('div', { class: 'banner error', role: 'alert', text: state.loginError }) : null,
      el('a', { class: 'btn primary', href: '/oauth2/authorization/google', text: 'Sign in with Google' })
    );
    appEl.appendChild(el('div', { class: 'login' }, card));
  }

  function plate(small, big) {
    return el('div', { class: 'plate' }, el('div', { class: 'small', text: small }), el('div', { class: 'big', text: big }));
  }

  // ------------------------------------------------------------------ shell
  var studentTabs = [
    { id: 'room', label: 'My room' },
    { id: 'request', label: 'Request a swap' },
    { id: 'incoming', label: 'Incoming' },
    { id: 'sent', label: 'Sent' }
  ];
  var adminTabs = [
    { id: 'students', label: 'Students' },
    { id: 'rooms', label: 'Rooms' },
    { id: 'swaps', label: 'Swap requests' }
  ];

  var contentEl = null;
  var tabsEl = null;

  function renderShell() {
    clear(appEl);
    var tabs = state.me.role === 'ADMIN' ? adminTabs : studentTabs;
    if (!state.tab || !tabs.some(function (t) { return t.id === state.tab; })) state.tab = tabs[0].id;

    var signOut = el('button', { class: 'ghost-light', text: 'Sign out', onclick: logout });
    appEl.appendChild(el('header', { class: 'topbar' },
      el('h1', { text: 'Hostel room swap' }),
      el('div', { class: 'who' },
        el('span', { text: state.me.name }),
        el('span', { class: 'role', text: state.me.role === 'ADMIN' ? 'Admin' : 'Student' }),
        signOut)));

    tabsEl = el('nav', { class: 'tabs', role: 'tablist' });
    appEl.appendChild(tabsEl);
    drawTabs(tabs);

    contentEl = el('main', { id: 'content' });
    appEl.appendChild(contentEl);
    loadTab();
  }

  function drawTabs(tabs) {
    clear(tabsEl);
    tabs.forEach(function (t) {
      tabsEl.appendChild(el('button', {
        class: 'tab', role: 'tab', id: 'tab-' + t.id, 'aria-selected': t.id === state.tab ? 'true' : 'false',
        onclick: function () { state.tab = t.id; drawTabs(tabs); loadTab(); }
      }, t.label, t.id === 'incoming' && state.pendingIncoming ? el('span', { class: 'badge', text: String(state.pendingIncoming) }) : null));
    });
  }

  function logout() {
    fetch('/logout', { method: 'POST', credentials: 'same-origin', headers: { 'X-XSRF-TOKEN': csrfToken() } })
      .then(function () { window.location.replace('/'); },
            function () { window.location.replace('/'); });
  }

  function loadTab() {
    clear(contentEl);
    contentEl.appendChild(el('p', { class: 'hint', text: 'Loading\u2026' }));
    var loader = {
      room: viewMyRoom, request: viewRequest, incoming: viewIncoming, sent: viewSent,
      students: viewStudents, rooms: viewRooms, swaps: viewAllSwaps
    }[state.tab];
    loader().catch(function (err) {
      clear(contentEl);
      if (err && err.status === 401) { fail(err); return; }
      contentEl.appendChild(el('div', { class: 'banner error', role: 'alert', text: err.message || 'Could not load this page.' }));
    });
  }

  function refreshBadge() {
    return api('GET', '/api/student/swaps/incoming').then(function (list) {
      state.pendingIncoming = list.filter(function (s) { return s.status === 'PENDING'; }).length;
      if (tabsEl) drawTabs(studentTabs);
      return list;
    });
  }

  // ------------------------------------------------------------------ student views
  function viewMyRoom() {
    return Promise.all([api('GET', '/api/student/room'), refreshBadge()]).then(function (r) {
      var room = r[0];
      clear(contentEl);
      contentEl.appendChild(el('h2', { text: 'My room' }));
      if (!room) {
        contentEl.appendChild(el('div', { class: 'empty', text: 'No room is allocated to you yet. Contact the hostel office.' }));
        return;
      }
      contentEl.appendChild(el('div', { class: 'panel myroom' },
        plate(room.name + ' \u00B7 Floor ' + room.floor, room.roomNumber),
        el('div', { class: 'hint', text: 'Use "Request a swap" to ask another student to exchange rooms with you.' })));
    });
  }

  function viewRequest() {
    return Promise.all([api('GET', '/api/student/candidates'), api('GET', '/api/student/room'), refreshBadge()]).then(function (r) {
      var candidates = r[0], myRoom = r[1];
      clear(contentEl);
      contentEl.appendChild(el('h2', { text: 'Request a room swap' }));
      if (!myRoom) {
        contentEl.appendChild(el('div', { class: 'empty', text: 'You have no room allocated, so you cannot request a swap.' }));
        return;
      }
      var composeBox = el('div');
      var search = el('input', { type: 'search', placeholder: 'Search by name, roll number or room', 'aria-label': 'Search students' });
      var listBox = el('div', { class: 'list' });

      function drawList() {
        var q = search.value.trim().toLowerCase();
        clear(listBox);
        var shown = candidates.filter(function (c) {
          return !q || (c.name + ' ' + c.rollNumber + ' ' + c.roomLabel).toLowerCase().indexOf(q) !== -1;
        });
        if (!shown.length) {
          listBox.appendChild(el('div', { class: 'empty', text: candidates.length ? 'No student matches your search.' : 'No other student has a room allocated yet.' }));
          return;
        }
        shown.forEach(function (c) {
          listBox.appendChild(el('div', { class: 'cand' },
            el('div', null, el('strong', { text: c.name }), ' ', el('span', { class: 'hint', text: c.rollNumber }),
              el('div', { class: 'hint', text: c.roomLabel })),
            el('button', { text: 'Request swap', onclick: function () { openCompose(c); } })));
        });
      }

      function openCompose(c) {
        clear(composeBox);
        var msg = el('textarea', { rows: '3', maxlength: '500', placeholder: 'Optional message, e.g. why you would like to swap' });
        var errBox = el('div', { class: 'form-error', role: 'alert', hidden: true });
        var send = el('button', { class: 'primary', text: 'Send request' });
        send.addEventListener('click', function () {
          setBusy(send, true);
          errBox.hidden = true;
          api('POST', '/api/student/swaps', { recipientId: c.id, message: msg.value })
            .then(function () {
              toast('Swap request sent to ' + c.name + '.', 'success');
              state.tab = 'sent';
              drawTabs(studentTabs);
              loadTab();
            })
            .catch(function (err) { setBusy(send, false); fail(err, errBox); });
        });
        composeBox.appendChild(el('div', { class: 'panel' },
          el('h3', { text: 'Swap with ' + c.name }),
          el('div', { class: 'swap-rooms', style: 'margin-top:.75rem' },
            el('div', { class: 'side' }, el('div', { class: 'hint', text: 'Your room' }), plate('', myRoom.roomNumber)),
            el('span', { class: 'swap-glyph', text: '\u21C4' }),
            el('div', { class: 'side' }, el('div', { class: 'hint', text: c.name + '\u2019s room' }), plate('', c.roomLabel.split('Room ').pop()))),
          el('div', { class: 'field' }, el('label', { for: 'swap-msg', text: 'Message' }),
            (msg.id = 'swap-msg', msg)),
          errBox,
          el('div', { class: 'actions' }, send,
            el('button', { text: 'Cancel', onclick: function () { clear(composeBox); } }))));
        msg.focus();
      }

      search.addEventListener('input', drawList);
      contentEl.appendChild(composeBox);
      contentEl.appendChild(el('div', { class: 'field' }, search));
      contentEl.appendChild(listBox);
      drawList();
    });
  }

  function viewIncoming() {
    return refreshBadge().then(function (list) {
      clear(contentEl);
      contentEl.appendChild(el('h2', { text: 'Incoming requests' }));
      if (!list.length) {
        contentEl.appendChild(el('div', { class: 'empty', text: 'Nobody has asked to swap rooms with you.' }));
        return;
      }
      list.forEach(function (s) { contentEl.appendChild(swapCard(s, 'incoming')); });
    });
  }

  function viewSent() {
    return Promise.all([api('GET', '/api/student/swaps/outgoing'), refreshBadge()]).then(function (r) {
      var list = r[0];
      clear(contentEl);
      contentEl.appendChild(el('h2', { text: 'Requests you sent' }));
      if (!list.length) {
        contentEl.appendChild(el('div', { class: 'empty', text: 'You have not sent any swap requests.' }));
        return;
      }
      list.forEach(function (s) { contentEl.appendChild(swapCard(s, 'sent')); });
    });
  }

  /** mode: 'incoming' | 'sent' | 'admin' */
  function swapCard(s, mode) {
    var title = mode === 'incoming' ? 'From ' + s.applicantName + ' (' + s.applicantRollNumber + ')'
              : mode === 'sent' ? 'To ' + s.recipientName + ' (' + s.recipientRollNumber + ')'
              : s.applicantName + ' \u2192 ' + s.recipientName;

    var card = el('div', { class: 'swap-card' },
      el('div', { class: 'swap-head' },
        el('h3', { text: title }),
        el('span', { class: 'pill ' + s.status, text: s.status.charAt(0) + s.status.slice(1).toLowerCase() })),
      el('div', { class: 'swap-rooms' },
        el('div', { class: 'side' }, el('div', { class: 'who-line', text: s.applicantName + (mode === 'sent' ? ' (you)' : '') }),
          plate('', s.applicantRoom)),
        el('span', { class: 'swap-glyph', text: '\u21C4' }),
        el('div', { class: 'side' }, el('div', { class: 'who-line', text: s.recipientName + (mode === 'incoming' ? ' (you)' : '') }),
          plate('', s.recipientRoom))),
      s.applicantMessage ? el('div', { class: 'msg' }, el('div', { class: 'by', text: s.applicantName + ' wrote' }), s.applicantMessage) : null,
      s.recipientMessage ? el('div', { class: 'msg' }, el('div', { class: 'by', text: s.recipientName + ' replied' }), s.recipientMessage) : null,
      el('div', { class: 'hint', text: 'Sent ' + fmtDate(s.createdAt) + (s.updatedAt !== s.createdAt ? ' \u00B7 Updated ' + fmtDate(s.updatedAt) : '') }));

    if (s.status !== 'PENDING') return card;

    if (mode === 'incoming') {
      var reply = el('textarea', { rows: '2', maxlength: '500', placeholder: 'Optional reply', 'aria-label': 'Reply message' });
      var accept = el('button', { class: 'primary', text: 'Accept and swap rooms' });
      var reject = el('button', { class: 'danger', text: 'Reject' });
      var buttons = [accept, reject];
      function respond(kind) {
        if (kind === 'accept' && !window.confirm('Accept this request? Your rooms will be swapped immediately.')) return;
        buttons.forEach(function (b) { setBusy(b, true); });
        api('POST', '/api/student/swaps/' + s.id + '/' + kind, { message: reply.value })
          .then(function () {
            toast(kind === 'accept' ? 'Request accepted. Your rooms have been swapped.' : 'Request rejected.', 'success');
            loadTab();
          })
          .catch(function (err) {
            buttons.forEach(function (b) { setBusy(b, false); });
            fail(err);
            loadTab();   // status may have changed (e.g. cancelled automatically)
          });
      }
      accept.addEventListener('click', function () { respond('accept'); });
      reject.addEventListener('click', function () { respond('reject'); });
      card.appendChild(el('div', { class: 'field', style: 'margin-top:.75rem' }, reply));
      card.appendChild(el('div', { class: 'actions' }, accept, reject));
    } else if (mode === 'sent') {
      var cancel = el('button', { class: 'danger', text: 'Cancel request' });
      cancel.addEventListener('click', function () {
        setBusy(cancel, true);
        api('POST', '/api/student/swaps/' + s.id + '/cancel')
          .then(function () { toast('Request cancelled.', 'success'); loadTab(); })
          .catch(function (err) { setBusy(cancel, false); fail(err); loadTab(); });
      });
      card.appendChild(el('div', { class: 'actions', style: 'margin-top:.75rem' }, cancel));
    }
    return card;
  }

  // ------------------------------------------------------------------ admin views
  function viewStudents() {
    return api('GET', '/api/admin/students').then(function (list) {
      clear(contentEl);
      contentEl.appendChild(el('h2', { text: 'Students' }));

      var f = {
        roll: el('input', { id: 'f-roll', maxlength: '30' }),
        first: el('input', { id: 'f-first', maxlength: '50' }),
        last: el('input', { id: 'f-last', maxlength: '50' }),
        email: el('input', { id: 'f-email', type: 'email', maxlength: '255' })
      };
      var errBox = el('div', { class: 'form-error', role: 'alert', hidden: true });
      var add = el('button', { class: 'primary', text: 'Add student' });
      add.addEventListener('click', function () {
        setBusy(add, true); errBox.hidden = true;
        api('POST', '/api/admin/students', {
          rollNumber: f.roll.value, firstName: f.first.value, lastName: f.last.value, email: f.email.value
        }).then(function () { toast('Student added.', 'success'); loadTab(); })
          .catch(function (err) { setBusy(add, false); fail(err, errBox); });
      });
      contentEl.appendChild(el('div', { class: 'panel' },
        el('h3', { text: 'Add a student' }),
        el('div', { class: 'row', style: 'margin-top:.75rem' },
          field('Roll number', f.roll), field('First name', f.first), field('Last name', f.last), field('Google email', f.email)),
        errBox, add));

      if (!list.length) {
        contentEl.appendChild(el('div', { class: 'empty', text: 'No students yet.' }));
        return;
      }
      var tbody = el('tbody');
      list.forEach(function (s) {
        var del = el('button', { class: 'danger', text: 'Delete' });
        del.addEventListener('click', function () {
          if (!window.confirm('Delete ' + s.firstName + ' ' + s.lastName + '?')) return;
          setBusy(del, true);
          api('DELETE', '/api/admin/students/' + s.id)
            .then(function () { toast('Student deleted.', 'success'); loadTab(); })
            .catch(function (err) { setBusy(del, false); fail(err); });
        });
        tbody.appendChild(el('tr', null,
          el('td', { text: s.rollNumber }), el('td', { text: s.firstName + ' ' + s.lastName }),
          el('td', { text: s.email }), el('td', { text: s.roomLabel || 'No room' }), el('td', null, del)));
      });
      contentEl.appendChild(el('div', { class: 'table-wrap' }, el('table', null,
        el('thead', null, el('tr', null, el('th', { text: 'Roll number' }), el('th', { text: 'Name' }),
          el('th', { text: 'Email' }), el('th', { text: 'Room' }), el('th', { text: '' }))), tbody)));
    });
  }

  function field(label, input) {
    return el('div', { class: 'field' }, el('label', { for: input.id, text: label }), input);
  }

  function viewRooms() {
    return Promise.all([api('GET', '/api/admin/rooms'), api('GET', '/api/admin/students')]).then(function (r) {
      var rooms = r[0], students = r[1];
      clear(contentEl);
      contentEl.appendChild(el('h2', { text: 'Rooms' }));

      var formBox = el('div');
      contentEl.appendChild(formBox);

      function openForm(room) {
        clear(formBox);
        var f = {
          name: el('input', { id: 'r-name', maxlength: '100', value: room ? room.name : '' }),
          floor: el('input', { id: 'r-floor', type: 'number', min: '0', max: '100', value: room ? String(room.floor) : '' }),
          number: el('input', { id: 'r-number', maxlength: '20', value: room ? room.roomNumber : '' }),
          occupant: el('select', { id: 'r-occ' })
        };
        f.occupant.appendChild(el('option', { value: '', text: 'Vacant' }));
        students.forEach(function (s) {
          var isCurrent = room && room.studentId === s.id;
          if (s.roomLabel && !isCurrent) return;   // already holds another room
          var o = el('option', { value: String(s.id), text: s.rollNumber + ' \u2013 ' + s.firstName + ' ' + s.lastName });
          if (isCurrent) o.selected = true;
          f.occupant.appendChild(o);
        });
        var errBox = el('div', { class: 'form-error', role: 'alert', hidden: true });
        var save = el('button', { class: 'primary', text: room ? 'Save changes' : 'Add room' });
        save.addEventListener('click', function () {
          setBusy(save, true); errBox.hidden = true;
          var body = {
            name: f.name.value, floor: f.floor.value === '' ? null : Number(f.floor.value),
            roomNumber: f.number.value, studentId: f.occupant.value === '' ? null : Number(f.occupant.value)
          };
          var call = room ? api('PUT', '/api/admin/rooms/' + room.id, body) : api('POST', '/api/admin/rooms', body);
          call.then(function () { toast(room ? 'Room updated.' : 'Room added.', 'success'); loadTab(); })
              .catch(function (err) { setBusy(save, false); fail(err, errBox); });
        });
        formBox.appendChild(el('div', { class: 'panel' },
          el('h3', { text: room ? 'Edit room ' + room.roomNumber : 'Add a room' }),
          el('div', { class: 'row', style: 'margin-top:.75rem' },
            field('Hostel / block', f.name), field('Floor', f.floor), field('Room number', f.number), field('Occupant', f.occupant)),
          room ? el('p', { class: 'hint', text: 'Changing the occupant cancels any pending swap requests involving the affected students.' }) : null,
          errBox,
          el('div', { class: 'actions' }, save,
            room ? el('button', { text: 'Cancel', onclick: function () { openForm(null); } }) : null)));
      }
      openForm(null);

      if (!rooms.length) {
        contentEl.appendChild(el('div', { class: 'empty', text: 'No rooms yet.' }));
        return;
      }
      var tbody = el('tbody');
      rooms.forEach(function (rm) {
        var edit = el('button', { text: 'Edit', onclick: function () { openForm(rm); window.scrollTo(0, 0); } });
        var del = el('button', { class: 'danger', text: 'Delete' });
        del.addEventListener('click', function () {
          if (!window.confirm('Delete room ' + rm.roomNumber + '?')) return;
          setBusy(del, true);
          api('DELETE', '/api/admin/rooms/' + rm.id)
            .then(function () { toast('Room deleted.', 'success'); loadTab(); })
            .catch(function (err) { setBusy(del, false); fail(err); });
        });
        tbody.appendChild(el('tr', null,
          el('td', { text: rm.name }), el('td', { text: String(rm.floor) }), el('td', { text: rm.roomNumber }),
          el('td', { text: rm.studentName ? rm.studentName + ' (' + rm.studentRollNumber + ')' : 'Vacant' }),
          el('td', null, el('div', { class: 'actions' }, edit, del))));
      });
      contentEl.appendChild(el('div', { class: 'table-wrap' }, el('table', null,
        el('thead', null, el('tr', null, el('th', { text: 'Hostel / block' }), el('th', { text: 'Floor' }),
          el('th', { text: 'Room' }), el('th', { text: 'Occupant' }), el('th', { text: '' }))), tbody)));
    });
  }

  function viewAllSwaps() {
    return api('GET', '/api/admin/swaps').then(function (list) {
      clear(contentEl);
      contentEl.appendChild(el('h2', { text: 'All swap requests' }));
      if (!list.length) {
        contentEl.appendChild(el('div', { class: 'empty', text: 'No swap requests have been made yet.' }));
        return;
      }
      list.forEach(function (s) { contentEl.appendChild(swapCard(s, 'admin')); });
    });
  }

  // ------------------------------------------------------------------ bootstrap
  function render() {
    if (!state.me) renderLogin(); else renderShell();
  }

  function init() {
    var params = new URLSearchParams(window.location.search);
    if (params.get('error')) {
      state.loginError = params.get('error');
      window.history.replaceState({}, '', window.location.pathname);
    }
    api('GET', '/api/me')
      .then(function (me) { state.me = me; render(); })
      .catch(function (err) {
        state.me = null;
        if (err.status !== 401 && !state.loginError) state.loginError = err.message;
        render();
      });
  }

  init();
})();
