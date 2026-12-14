/* City Care Hospital · MediBook front end.
   Plain JavaScript that talks to the Spring Boot REST API under /api. */

const state = { doctors: [], patients: [], appointments: [] };
const booking = { spec: 'All', date: null, doctor: null, slot: null, patientId: null, newPatient: null, pendingDoctor: null };
let apptFilter = 'ALL';
let doctorsPageSpec = 'All';

const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];

/* ---------- API ---------- */
async function api(path, options = {}) {
    const res = await fetch('/api' + path, {
        headers: { 'Content-Type': 'application/json' },
        ...options,
        body: options.body ? JSON.stringify(options.body) : undefined
    });
    const data = await res.json().catch(() => null);
    if (!res.ok) {
        const details = data?.details?.length ? ' (' + data.details.join('; ') + ')' : '';
        const err = new Error((data?.message || `Something went wrong (error ${res.status})`) + details);
        err.status = res.status;
        throw err;
    }
    return data;
}

async function loadAll() {
    try {
        [state.doctors, state.patients, state.appointments] = await Promise.all([
            api('/doctors'), api('/patients'), api('/appointments')
        ]);
        $('#spec-list').innerHTML = specs().map(s => `<option value="${esc(s)}">`).join('');
    } catch {
        toast('Could not reach the server. Start MediBookApplication in IntelliJ and reload.', true);
    }
}

/* ---------- Formatting ---------- */
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const toDate = iso => new Date(iso);
const isoDay = d => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const time = iso => toDate(iso).toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit' }).replace(' ', ' ');
const longDay = iso => toDate(iso).toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long' });
const shortDate = iso => toDate(iso).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });
const clock = t => {
    const [h, m] = t.slice(0, 5).split(':').map(Number);
    const d = new Date(); d.setHours(h, m, 0, 0);
    return d.toLocaleTimeString('en-IN', { hour: 'numeric', minute: m ? '2-digit' : undefined }).replace(' ', ' ');
};
const hours = d => `${clock(d.workStart)} to ${clock(d.workEnd)}`;
const initials = n => n.split(/\s+/).map(w => w[0]).slice(0, 2).join('').toUpperCase();
const firstName = n => n.split(' ')[0];

/** Doctor photo, falling back to initials if there's no photo or it fails to load. */
function photo(d) {
    const fallback = `<div class="initials">${esc(initials(d.name))}</div>`;
    if (!d.photoUrl) return fallback;
    return `<img src="${esc(d.photoUrl)}" alt="Dr. ${esc(d.name)}" loading="lazy"
                 onerror="this.outerHTML='${fallback.replace(/"/g, '&quot;')}'">`;
}

/* ---------- Toast ---------- */
let toastTimer;
function toast(msg, isError = false) {
    const t = $('#toast');
    t.textContent = msg;
    t.className = 'show' + (isError ? ' error' : '');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => t.className = '', 4000);
}

/* ---------- Router ---------- */
const PAGES = { home: renderHome, doctors: renderDoctorsPage, book: renderBookStart,
                appointments: renderAppointments, patients: renderPatients };

async function route() {
    const page = PAGES[location.hash.slice(1)] ? location.hash.slice(1) : 'home';
    $$('.page').forEach(p => p.classList.toggle('active', p.id === 'page-' + page));
    const navKey = page === 'patients' ? 'appointments' : page;
    $$('.main-nav a').forEach(a => a.classList.toggle('active', a.dataset.page === navKey));
    window.scrollTo(0, 0);
    await loadAll();
    PAGES[page]();
}

const specs = () => [...new Set(state.doctors.map(d => d.specialization))];

/* ---------- Home ---------- */
const DEPT_ICONS = {
    cardiology: '<path d="M16 27s-10-6-10-14a5.5 5.5 0 0 1 10-3.2A5.5 5.5 0 0 1 26 13c0 8-10 14-10 14z"/><path d="M7 16h5l2-4 3 7 2-3h6"/>',
    orthopedics: '<path d="M11 5a3 3 0 1 0-4 4l14 14a3 3 0 1 0 4 4 3 3 0 1 0 0-4L11 9"/>',
    dermatology: '<path d="M16 4c4 6 8 10 8 15a8 8 0 0 1-16 0c0-5 4-9 8-15z"/><path d="M12 19a4 4 0 0 0 4 4"/>',
    neurology: '<path d="M13 5a4 4 0 0 0-4 4 4 4 0 0 0-3 6 4 4 0 0 0 3 6 4 4 0 0 0 7 2V7a4 4 0 0 0-3-2zM19 5a4 4 0 0 1 4 4 4 4 0 0 1 3 6 4 4 0 0 1-3 6 4 4 0 0 1-7 2"/>',
    pediatrics: '<circle cx="16" cy="11" r="5"/><path d="M14 10h.01M18 10h.01M14 13a3 3 0 0 0 4 0M8 28a8 8 0 0 1 16 0"/>',
    'general medicine': '<path d="M9 4v8a5 5 0 0 0 10 0V4M14 17v3a6 6 0 0 0 12 0v-3"/><circle cx="26" cy="14" r="3"/>'
};
const deptIcon = s => `<svg viewBox="0 0 32 32" aria-hidden="true">${DEPT_ICONS[s.toLowerCase()] || DEPT_ICONS['general medicine']}</svg>`;

function docCard(d) {
    return `
    <article class="doc">
        <div class="doc-photo">${photo(d)}</div>
        <h3>Dr. ${esc(d.name)}</h3>
        <div class="spec">${esc(d.specialization)}</div>
        <div class="hours">OPD ${hours(d)}, Monday to Saturday</div>
        <button class="btn btn-quiet btn-sm" data-book="${d.id}">Book with Dr. ${esc(firstName(d.name))}</button>
    </article>`;
}
function wireBookButtons(root) {
    $$('[data-book]', root).forEach(b => b.onclick = () => {
        booking.pendingDoctor = Number(b.dataset.book);
        location.hash = 'book';
    });
}

function renderHome() {
    const now = new Date();
    const weekAhead = new Date(now.getTime() + 7 * 864e5);
    $('#stat-doctors').textContent = state.doctors.length;
    $('#stat-depts').textContent = specs().length;
    $('#stat-upcoming').textContent = state.appointments
        .filter(a => a.status === 'BOOKED' && toDate(a.startTime) > now && toDate(a.startTime) < weekAhead).length;

    // finder
    $('#finder-dept').innerHTML = '<option value="All">Any department</option>' +
        specs().map(s => `<option>${esc(s)}</option>`).join('');
    const fd = $('#finder-date');
    fd.min = isoDay(now);
    if (!fd.value || fd.value < fd.min) fd.value = fd.min;

    $('#home-doctors').innerHTML = state.doctors.slice(0, 4).map(docCard).join('');
    wireBookButtons($('#home-doctors'));

    const byDept = {};
    state.doctors.forEach(d => (byDept[d.specialization] ??= []).push(d));
    $('#departments').innerHTML = Object.entries(byDept).map(([s, docs]) => `
        <li><button data-spec="${esc(s)}">
            ${deptIcon(s)}
            <span><h3>${esc(s)}</h3><p>${docs.map(d => 'Dr. ' + esc(d.name)).join(', ')}</p></span>
        </button></li>`).join('');
    $$('#departments button').forEach(b => b.onclick = () => { booking.spec = b.dataset.spec; location.hash = 'book'; });

    showNextFree();
}

/** "Earliest free slot today" line under the finder. */
async function showNextFree() {
    const note = $('#hero-note');
    const today = isoDay(new Date());
    try {
        const all = await Promise.all(state.doctors.map(async d =>
            ({ d, slots: await api(`/doctors/${d.id}/available-slots?date=${today}`) })));
        const best = all.filter(x => x.slots.length).sort((a, b) => toDate(a.slots[0]) - toDate(b.slots[0]))[0];
        note.innerHTML = best
            ? `Earliest slot today: <strong>Dr. ${esc(best.d.name)}</strong> (${esc(best.d.specialization)}) at <strong>${time(best.slots[0])}</strong>`
            : 'All of today\'s slots are taken. Tomorrow\'s OPD has openings.';
    } catch { note.textContent = ''; }
}

/* ---------- Find a doctor ---------- */
function renderDoctorsPage() {
    const all = ['All', ...specs()];
    if (!all.includes(doctorsPageSpec)) doctorsPageSpec = 'All';
    $('#doctor-filter').innerHTML = all.map(s =>
        `<button class="chip ${s === doctorsPageSpec ? 'active' : ''}" data-spec="${esc(s)}">${s === 'All' ? 'All departments' : esc(s)}</button>`).join('');
    $$('#doctor-filter .chip').forEach(c => c.onclick = () => { doctorsPageSpec = c.dataset.spec; renderDoctorsPage(); });
    const list = state.doctors.filter(d => doctorsPageSpec === 'All' || d.specialization === doctorsPageSpec);
    $('#doctor-list').innerHTML = list.map(docCard).join('');
    wireBookButtons($('#doctor-list'));
    $('#spec-list').innerHTML = specs().map(s => `<option value="${esc(s)}">`).join('');
}

/* ---------- Booking ---------- */
function goStep(step) {
    $$('#page-book .step').forEach(p => p.hidden = p.dataset.panel !== String(step));
    $('#progress').hidden = step === 'done';
    $$('#progress li').forEach(li => {
        const n = Number(li.dataset.step);
        li.classList.toggle('active', n === step);
        li.classList.toggle('done', typeof step === 'number' && n < step);
    });
    window.scrollTo(0, 0);
}

function renderBookStart() {
    booking.doctor = booking.slot = booking.newPatient = null;
    renderSpecFilter();
    renderPickList();
    goStep(1);
    if (booking.pendingDoctor) {
        pickDoctor(booking.pendingDoctor);
        booking.pendingDoctor = null;
    }
}

function renderSpecFilter() {
    const all = ['All', ...specs()];
    if (!all.includes(booking.spec)) booking.spec = 'All';
    $('#spec-filter').innerHTML = all.map(s =>
        `<button class="chip ${s === booking.spec ? 'active' : ''}" data-spec="${esc(s)}">${s === 'All' ? 'All departments' : esc(s)}</button>`).join('');
    $$('#spec-filter .chip').forEach(c => c.onclick = () => { booking.spec = c.dataset.spec; renderSpecFilter(); renderPickList(); });
}

function renderPickList() {
    const list = state.doctors.filter(d => booking.spec === 'All' || d.specialization === booking.spec);
    $('#book-doctors').innerHTML = list.map(d => `
        <button class="pick" data-id="${d.id}">
            <div class="thumb">${photo(d)}</div>
            <div><h3>Dr. ${esc(d.name)}</h3><p>${esc(d.specialization)}, OPD ${hours(d)}</p></div>
            <span class="go">Choose</span>
        </button>`).join('') || '<div class="empty">No doctors in this department yet.</div>';
    $$('#book-doctors .pick').forEach(el => el.onclick = () => pickDoctor(Number(el.dataset.id)));
}

const doctorHeader = d => `
    <div class="thumb">${photo(d)}</div>
    <div><h3>Dr. ${esc(d.name)}</h3><p>${esc(d.specialization)}, OPD ${hours(d)}</p></div>`;

/** Next 7 OPD days (Sunday is closed). */
function opdDays() {
    const days = [];
    const d = new Date(); d.setHours(0, 0, 0, 0);
    while (days.length < 7) {
        if (d.getDay() !== 0) days.push(new Date(d));
        d.setDate(d.getDate() + 1);
    }
    return days;
}

function pickDoctor(id) {
    booking.doctor = state.doctors.find(d => d.id === id);
    if (!booking.doctor) return;
    $('#chosen-doctor').innerHTML = doctorHeader(booking.doctor);

    const days = opdDays().map(isoDay);
    if (!days.includes(booking.date)) booking.date = days[0];
    renderDateStrip();
    goStep(2);
    loadSlots();
}

function renderDateStrip() {
    $('#date-strip').innerHTML = opdDays().map(d => {
        const iso = isoDay(d);
        const label = iso === isoDay(new Date()) ? 'Today' : d.toLocaleDateString('en-IN', { weekday: 'short' });
        return `<button class="day ${iso === booking.date ? 'selected' : ''}" data-date="${iso}">
                    <small>${label}</small><strong>${d.getDate()}</strong><small>${d.toLocaleDateString('en-IN', { month: 'short' })}</small>
                </button>`;
    }).join('');
    $$('#date-strip .day').forEach(b => b.onclick = () => { booking.date = b.dataset.date; renderDateStrip(); loadSlots(); });
}

async function loadSlots() {
    const area = $('#slot-area');
    area.innerHTML = '<div class="empty">Checking Dr. ' + esc(booking.doctor.name) + '\'s calendar…</div>';
    try {
        const slots = await api(`/doctors/${booking.doctor.id}/available-slots?date=${booking.date}`);
        if (!slots.length) {
            area.innerHTML = `<div class="empty">No free times on ${longDay(booking.date + 'T00:00')}. Pick another day above.</div>`;
            return;
        }
        const groups = { Morning: [], Afternoon: [], Evening: [] };
        slots.forEach(s => {
            const h = toDate(s).getHours();
            groups[h < 12 ? 'Morning' : h < 16 ? 'Afternoon' : 'Evening'].push(s);
        });
        area.innerHTML = Object.entries(groups).filter(([, s]) => s.length).map(([name, s]) => `
            <div class="slot-group">
                <h4>${name}</h4>
                <div class="slots">${s.map(x => `<button class="slot" data-slot="${x}">${time(x)}</button>`).join('')}</div>
            </div>`).join('');
        $$('.slot').forEach(b => b.onclick = () => {
            booking.slot = b.dataset.slot;
            $('#book-patient').innerHTML = '<option value="">Select your name</option>' +
                state.patients.map(p => `<option value="${p.id}">${esc(p.name)}, mobile ending ${esc(p.phone.slice(-4))}</option>`).join('');
            if (booking.patientId) $('#book-patient').value = booking.patientId;
            goStep(3);
        });
    } catch (e) {
        area.innerHTML = `<div class="empty">${esc(e.message)}</div>`;
    }
}

const activeTab = () => $('#patient-tabs .active').dataset.tab;
function formData(form) {
    const o = Object.fromEntries(new FormData(form));
    Object.keys(o).forEach(k => { if (o[k] === '') o[k] = null; });
    return o;
}

function toConfirm() {
    if (activeTab() === 'new') {
        const f = $('#book-new-patient');
        if (!f.reportValidity()) return;
        booking.newPatient = formData(f);
    } else {
        const v = $('#book-patient').value;
        if (!v) { toast('Select your name from the list, or choose "First visit".', true); return; }
        booking.patientId = Number(v);
        booking.newPatient = null;
    }
    const d = booking.doctor;
    const who = booking.newPatient ? booking.newPatient.name : state.patients.find(p => p.id === booking.patientId).name;
    const reason = $('#book-reason').value.trim();
    const end = new Date(toDate(booking.slot).getTime() + 30 * 60000);
    $('#slip').innerHTML = `
        <div class="slip-top">
            <div class="thumb">${photo(d)}</div>
            <div>
                <div class="slip-when">${longDay(booking.slot)}, ${time(booking.slot)}</div>
                <p>Dr. ${esc(d.name)}, ${esc(d.specialization)}</p>
            </div>
        </div>
        <dl>
            <dt>Patient</dt><dd>${esc(who)}${booking.newPatient ? ' (new registration)' : ''}</dd>
            <dt>Consultation</dt><dd>30 minutes, ends ${end.toLocaleTimeString('en-IN', { hour: 'numeric', minute: '2-digit' })}</dd>
            <dt>Reason</dt><dd>${reason ? esc(reason) : '<span class="muted">Not given</span>'}</dd>
            <dt>Where</dt><dd>City Care Hospital, Anna Nagar. Report to the OPD front desk.</dd>
        </dl>`;
    goStep(4);
}

async function confirmBooking() {
    const btn = $('#confirm-booking');
    btn.disabled = true;
    try {
        if (booking.newPatient) {
            const p = await api('/patients', { method: 'POST', body: booking.newPatient });
            booking.patientId = p.id;
            booking.newPatient = null;
            $('#book-new-patient').reset();
            state.patients.push(p);
        }
        const a = await api('/appointments', {
            method: 'POST',
            body: { doctorId: booking.doctor.id, patientId: booking.patientId,
                    startTime: booking.slot.slice(0, 16), reason: $('#book-reason').value.trim() || null }
        });
        $('#done-details').innerHTML = `
            <p><strong>${esc(a.patientName)}</strong> with Dr. ${esc(a.doctorName)}</p>
            <p>${longDay(a.startTime)} at <strong>${time(a.startTime)}</strong></p>
            <p class="muted">Appointment number ${a.id}</p>`;
        $('#book-reason').value = '';
        goStep('done');
    } catch (e) {
        toast(e.message, true);
        if (e.status === 409 && /slot/i.test(e.message)) { goStep(2); loadSlots(); }
    } finally {
        btn.disabled = false;
    }
}

/* ---------- Staff desk ---------- */
function renderAppointments() {
    $$('#status-filter .chip').forEach(c => c.classList.toggle('active', c.dataset.status === apptFilter));
    const docById = Object.fromEntries(state.doctors.map(d => [d.id, d]));
    const rows = state.appointments
        .filter(a => apptFilter === 'ALL' || a.status === apptFilter)
        .sort((a, b) => toDate(a.startTime) - toDate(b.startTime));
    const label = { BOOKED: 'Booked', COMPLETED: 'Completed', CANCELLED: 'Cancelled' };

    $('#appt-rows').innerHTML = rows.map(a => {
        const d = docById[a.doctorId] || { name: a.doctorName };
        return `
        <tr>
            <td>${a.id}</td>
            <td class="nowrap">${time(a.startTime)}<small>${shortDate(a.startTime)}</small></td>
            <td class="nowrap">${esc(a.patientName)}</td>
            <td><div class="who">${photo(d)} Dr. ${esc(a.doctorName)}</div></td>
            <td>${a.reason ? esc(a.reason) : '<span class="muted">Not given</span>'}</td>
            <td><span class="status status-${a.status}">${label[a.status]}</span></td>
            <td>${a.status === 'BOOKED' ? `<div class="row-actions">
                <button class="btn btn-quiet btn-sm" data-act="complete" data-id="${a.id}">Mark as seen</button>
                <button class="btn btn-quiet btn-sm" data-act="cancel" data-id="${a.id}">Cancel</button></div>` : ''}</td>
        </tr>`;
    }).join('') || `<tr><td colspan="7"><div class="empty">No appointments with this status.</div></td></tr>`;

    $$('#appt-rows [data-act]').forEach(b => b.onclick = async () => {
        b.disabled = true;
        try {
            const r = await api(`/appointments/${b.dataset.id}/${b.dataset.act}`, { method: 'PATCH' });
            toast(r.status === 'CANCELLED' ? `Appointment ${r.id} cancelled` : `Appointment ${r.id} marked as seen`);
            await loadAll();
            renderAppointments();
        } catch (e) { toast(e.message, true); b.disabled = false; }
    });
}

function renderPatients() {
    const visits = {};
    state.appointments.filter(a => a.status !== 'CANCELLED').forEach(a => visits[a.patientId] = (visits[a.patientId] || 0) + 1);
    $('#patient-rows').innerHTML = state.patients.map(p => `
        <tr>
            <td>${p.id}</td>
            <td class="nowrap"><strong>${esc(p.name)}</strong></td>
            <td class="nowrap">${esc(p.phone)}</td>
            <td>${esc(p.email)}</td>
            <td class="nowrap">${p.dateOfBirth ? shortDate(p.dateOfBirth + 'T00:00') : '<span class="muted">Not given</span>'}</td>
            <td>${visits[p.id] || 0}</td>
        </tr>`).join('') || `<tr><td colspan="6"><div class="empty">No patients registered yet.</div></td></tr>`;
}

/* ---------- Modal forms ---------- */
function wireModal(formSel, path, msg, after) {
    const form = $(formSel);
    form.onsubmit = async ev => {
        ev.preventDefault();
        const body = formData(form);
        if (body.workStart) body.workStart = body.workStart.slice(0, 5);
        if (body.workEnd) body.workEnd = body.workEnd.slice(0, 5);
        try {
            await api(path, { method: 'POST', body });
            form.closest('dialog').close();
            form.reset();
            toast(msg);
            await loadAll();
            after();
        } catch (e) { toast(e.message, true); }
    };
}

/* ---------- Start ---------- */
document.addEventListener('DOMContentLoaded', () => {
    $$('[data-open]').forEach(b => b.onclick = () => $('#' + b.dataset.open).showModal());
    $$('[data-close]').forEach(b => b.onclick = () => b.closest('dialog').close());
    wireModal('#doctor-form', '/doctors', 'Doctor added', () => location.hash === '#doctors' ? renderDoctorsPage() : renderAppointments());
    wireModal('#patient-form', '/patients', 'Patient registered', renderPatients);

    $('#finder').onsubmit = ev => {
        ev.preventDefault();
        booking.spec = $('#finder-dept').value;
        booking.date = $('#finder-date').value;
        location.hash = 'book';
    };

    $$('[data-go]').forEach(b => b.onclick = () => goStep(Number(b.dataset.go)));
    $('#to-confirm').onclick = toConfirm;
    $('#confirm-booking').onclick = confirmBooking;
    $('#book-another').onclick = renderBookStart;

    $$('#patient-tabs button').forEach(t => t.onclick = () => {
        $$('#patient-tabs button').forEach(x => x.classList.toggle('active', x === t));
        $$('[data-tabpanel]').forEach(p => p.hidden = p.dataset.tabpanel !== t.dataset.tab);
    });
    $$('#status-filter .chip').forEach(c => c.onclick = () => { apptFilter = c.dataset.status; renderAppointments(); });

    window.addEventListener('hashchange', route);
    route();
});
