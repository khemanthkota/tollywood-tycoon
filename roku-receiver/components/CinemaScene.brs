sub init()
    m.menu = m.top.findNode("menu")
    m.status = m.top.findNode("status")
    m.host = ""
    m.code = ""
    m.modes = ["bid", "code", "trivia"]
    m.modeIndex = 0
    m.menu.observeField("buttonSelected", "choose")
    m.menu.setFocus(true)
    refresh()
end sub

sub refresh()
    m.status.text = "Host: " + m.host + "   Room: " + m.code + "   Game: " + m.modes[m.modeIndex]
end sub

sub choose()
    choice = m.menu.buttonSelected
    if choice = 0 or choice = 1
        m.edit = choice
        d = CreateObject("roSGNode", "KeyboardDialog")
        d.title = "Enter host IPv4 address"
        d.text = m.host
        if choice = 1
            d.title = "Enter six-digit room code"
            d.text = m.code
        end if
        d.buttons = ["Save", "Cancel"]
        d.observeField("buttonSelected", "saveEntry")
        m.top.dialog = d
    else if choice = 2
        m.modeIndex = (m.modeIndex + 1) mod 3
        refresh()
    else if choice = 3
        ip = CreateObject("roRegex", "^([0-9]{1,3}\.){3}[0-9]{1,3}$", "")
        code = CreateObject("roRegex", "^[0-9]{6}$", "")
        valid = ip.isMatch(m.host) and code.isMatch(m.code)
        if valid
            for each part in m.host.split(".")
                if val(part) > 255 then valid = false
            end for
        end if
        if valid
            m.status.text = "Room details accepted. Live transport is not implemented yet."
        else
            m.status.text = "Enter a valid IPv4 address and six-digit room code."
        end if
    end if
end sub

sub saveEntry()
    d = m.top.dialog
    if d = invalid then return
    if d.buttonSelected = 0
        if m.edit = 0
            m.host = d.text.trim()
        else
            m.code = d.text.trim()
        end if
    end if
    d.close = true
    refresh()
end sub
